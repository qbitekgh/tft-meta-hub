package pl.kubit.tft_meta_hub.tierlist;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pl.kubit.tft_meta_hub.tierlist.TierListDetails.CompositionView;
import pl.kubit.tft_meta_hub.tierlist.TierListDetails.ItemView;
import pl.kubit.tft_meta_hub.tierlist.TierListDetails.UnitView;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Input for adding or editing a composition. The board editor on the page sends one {@code units[i]} entry per
 * unit placed on the board, so the list holds only real units. Rules that need the whole composition (1–10 units,
 * one unit per hex, exactly one picture) are checked by the domain model. Like {@link TierListForm}, it is a plain
 * bean usable outside of Thymeleaf.
 */
@Getter
@Setter
@NoArgsConstructor
public class CompositionForm {

	public static final int MAX_UNITS = Composition.MAX_UNITS;
	public static final int ITEM_SLOTS = Composition.MAX_ITEMS_PER_UNIT;

	@NotBlank
	@Size(max = 100)
	private String name;

	@NotNull
	private Tier tier;

	@NotNull
	@Min(1)
	@Max(99)
	private Integer position;

	@NotNull
	private PlayStyle playStyle;

	@NotNull
	private Difficulty difficulty;

	@Size(max = Composition.MAX_TIPS_LENGTH)
	private String tips;

	private List<@Valid UnitForm> units = new ArrayList<>();

	public static CompositionForm empty() {
		CompositionForm form = new CompositionForm();
		form.position = 1;
		return form;
	}

	public static CompositionForm from(CompositionView composition) {
		CompositionForm form = new CompositionForm();
		form.name = composition.name();
		form.tier = composition.tier();
		form.position = composition.position();
		form.playStyle = composition.playStyle();
		form.difficulty = composition.difficulty();
		form.tips = composition.tips();
		composition.units().forEach(unit -> form.units.add(UnitForm.from(unit)));
		return form;
	}

	/** Entries where a champion was chosen (the editor never sends others, but a hand-made request might). */
	public List<UnitForm> selectedUnits() {
		return units.stream()
				.filter(unit -> unit.getChampionId() != null)
				.toList();
	}

	@Getter
	@Setter
	@NoArgsConstructor
	public static class UnitForm {

		private Long championId;

		private boolean carry;

		/** The unit whose portrait is the picture of the composition card. */
		private boolean cover;

		@NotNull
		@Min(1)
		@Max(3)
		private Integer starLevel = 2;

		@Min(0)
		@Max(BoardPosition.ROWS - 1)
		private Integer boardRow;

		@Min(0)
		@Max(BoardPosition.COLUMNS - 1)
		private Integer boardColumn;

		private List<Long> itemIds = new ArrayList<>();

		static UnitForm from(UnitView unit) {
			UnitForm form = new UnitForm();
			form.championId = unit.championId();
			form.carry = unit.carry();
			form.cover = unit.cover();
			form.starLevel = unit.starLevel();
			form.boardRow = unit.row();
			form.boardColumn = unit.column();
			form.itemIds = new ArrayList<>(unit.items().stream().map(ItemView::id).toList());
			return form;
		}

		/** Item slots where an item was chosen. */
		public List<Long> selectedItemIds() {
			return itemIds.stream()
					.filter(Objects::nonNull)
					.toList();
		}
	}
}
