package pl.kubit.tft_meta_hub.tierlist;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * A tier list of compositions for one patch. It is the aggregate root: compositions and their units
 * are changed only through its methods, which enforce the rules
 * (status transitions, archived lists are read-only, composition validation).
 */
@Entity
@Table(name = "tier_list")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TierList {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String title;

	/** Game patch, e.g. "16.3". */
	private String patch;

	private int setNumber;

	@Enumerated(EnumType.STRING)
	private TierListStatus status;

	private Instant publishedAt;

	private Instant updatedAt;

	@OneToMany(mappedBy = "tierList", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<Composition> compositions = new ArrayList<>();

	public static TierList createDraft(String title, String patch, int setNumber, Instant now) {
		TierList tierList = new TierList();
		tierList.title = title.strip();
		tierList.patch = patch.strip();
		tierList.setNumber = setNumber;
		tierList.status = TierListStatus.DRAFT;
		tierList.updatedAt = now;
		return tierList;
	}

	public void updateDetails(String title, String patch, Instant now) {
		requireEditable();
		this.title = title.strip();
		this.patch = patch.strip();
		this.updatedAt = now;
	}

	/** A new composition goes to the end of its tier. */
	public void addComposition(CompositionContent content, Instant now) {
		requireEditable();
		compositions.add(Composition.create(this, content, compositionsIn(content.tier()).size() + 1));
		this.updatedAt = now;
	}

	/** When the tier changes, the composition moves to the end of the new tier. */
	public void updateComposition(long compositionId, CompositionContent content, Instant now) {
		requireEditable();
		Composition composition = findComposition(compositionId);
		composition.update(content);
		if (composition.getTier() != content.tier()) {
			move(composition, content.tier(), Integer.MAX_VALUE);
		}
		this.updatedAt = now;
	}

	public void removeComposition(long compositionId, Instant now) {
		requireEditable();
		Composition removed = findComposition(compositionId);
		compositions.remove(removed);
		renumber(removed.getTier());
		this.updatedAt = now;
	}

	/**
	 * Drag and drop in the admin panel: puts the composition at {@code position} (1 = first) of {@code tier}.
	 * A position past the end means "last". Both the old and the new tier are numbered 1, 2, 3, ... again.
	 */
	public void moveComposition(long compositionId, Tier tier, int position, Instant now) {
		requireEditable();
		if (tier == null || position < 1) {
			throw new TierListRuleException("A composition needs a tier and a position of 1 or higher.");
		}
		move(findComposition(compositionId), tier, position);
		this.updatedAt = now;
	}

	/** Only a draft can be published. Archiving the previously published list is the caller's job. */
	public void publish(Instant now) {
		if (status != TierListStatus.DRAFT) {
			throw new TierListRuleException("Only a draft can be published.");
		}
		this.status = TierListStatus.PUBLISHED;
		this.publishedAt = now;
		this.updatedAt = now;
	}

	public void archive(Instant now) {
		if (status != TierListStatus.PUBLISHED) {
			throw new TierListRuleException("Only a published tier list can be archived.");
		}
		this.status = TierListStatus.ARCHIVED;
		this.updatedAt = now;
	}

	/**
	 * "Copy to new patch": a new draft with copies of all compositions. Allowed from any status,
	 * because copying an archived list is the way to reuse it.
	 */
	public TierList copyAsDraft(String newTitle, String newPatch, Instant now) {
		TierList copy = createDraft(newTitle, newPatch, setNumber, now);
		compositions.stream()
				.sorted(Composition.DISPLAY_ORDER)
				.forEach(composition -> copy.compositions.add(
						Composition.create(copy, composition.toContent(), composition.getPosition())));
		return copy;
	}

	public boolean isEditable() {
		return status != TierListStatus.ARCHIVED;
	}

	public boolean isDeletable() {
		return status == TierListStatus.DRAFT;
	}

	/** Compositions in display order: by tier, then by position inside the tier. */
	public List<Composition> getCompositions() {
		return compositions.stream()
				.sorted(Composition.DISPLAY_ORDER)
				.toList();
	}

	private void requireEditable() {
		if (!isEditable()) {
			throw new TierListRuleException("An archived tier list cannot be changed. Copy it to a new patch instead.");
		}
	}

	private void move(Composition composition, Tier tier, int position) {
		Tier oldTier = composition.getTier();
		List<Composition> target = new ArrayList<>(compositionsIn(tier));
		target.remove(composition);
		target.add(Math.min(position, target.size() + 1) - 1, composition);
		for (int i = 0; i < target.size(); i++) {
			target.get(i).placeAt(tier, i + 1);
		}
		if (oldTier != tier) {
			renumber(oldTier);
		}
	}

	/** Numbers the compositions of a tier 1, 2, 3, ... in their current order, so there are no gaps. */
	private void renumber(Tier tier) {
		List<Composition> inTier = compositionsIn(tier);
		for (int i = 0; i < inTier.size(); i++) {
			inTier.get(i).placeAt(tier, i + 1);
		}
	}

	private List<Composition> compositionsIn(Tier tier) {
		return compositions.stream()
				.filter(composition -> composition.getTier() == tier)
				.sorted(Comparator.comparingInt(Composition::getPosition))
				.toList();
	}

	private Composition findComposition(long compositionId) {
		return compositions.stream()
				.filter(composition -> Objects.equals(composition.getId(), compositionId))
				.findFirst()
				.orElseThrow(() -> new TierListNotFoundException(
						"Composition " + compositionId + " not found in tier list " + id));
	}
}
