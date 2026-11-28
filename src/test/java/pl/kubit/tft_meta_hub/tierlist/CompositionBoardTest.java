package pl.kubit.tft_meta_hub.tierlist;

import org.junit.jupiter.api.Test;
import pl.kubit.tft_meta_hub.gamedata.Champion;
import pl.kubit.tft_meta_hub.tierlist.CompositionContent.UnitContent;
import pl.kubit.tft_meta_hub.tierlist.TierListDetails.CompositionView;
import pl.kubit.tft_meta_hub.tierlist.TierListDetails.HexView;
import pl.kubit.tft_meta_hub.tierlist.TierListDetails.UnitView;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static pl.kubit.tft_meta_hub.tierlist.TierListFixtures.LATER;
import static pl.kubit.tft_meta_hub.tierlist.TierListFixtures.champion;
import static pl.kubit.tft_meta_hub.tierlist.TierListFixtures.draft;

/** Rules of the board: positions, one unit per hex and the composition picture. */
class CompositionBoardTest {

	private final Champion xayah = champion("Xayah", 1);
	private final Champion ornn = champion("Ornn", 4);

	@Test
	void shouldKeepPositionsAndCover_whenCompositionIsAdded() {
		TierList tierList = draft();

		tierList.addComposition(content(
				unit(xayah, new BoardPosition(3, 0), false),
				unit(ornn, new BoardPosition(0, 6), true)), LATER);

		List<CompositionUnit> units = tierList.getCompositions().getFirst().getUnits();
		assertThat(units).extracting(CompositionUnit::getPosition)
				.containsExactly(new BoardPosition(3, 0), new BoardPosition(0, 6));
		assertThat(units).extracting(CompositionUnit::isCover).containsExactly(false, true);
	}

	@Test
	void shouldReject_whenTwoUnitsStandOnSameHex() {
		CompositionContent content = content(
				unit(xayah, new BoardPosition(2, 3), true),
				unit(ornn, new BoardPosition(2, 3), false));

		assertThatThrownBy(() -> draft().addComposition(content, LATER))
				.isInstanceOf(TierListRuleException.class)
				.hasMessageContaining("same hex");
	}

	@Test
	void shouldReject_whenUnitHasNoPosition() {
		CompositionContent content = content(unit(xayah, null, true));

		assertThatThrownBy(() -> draft().addComposition(content, LATER))
				.isInstanceOf(TierListRuleException.class)
				.hasMessageContaining("Xayah has no position");
	}

	@Test
	void shouldReject_whenNoUnitOrTwoUnitsAreThePicture() {
		CompositionContent noCover = content(
				unit(xayah, new BoardPosition(3, 0), false),
				unit(ornn, new BoardPosition(3, 1), false));
		CompositionContent twoCovers = content(
				unit(xayah, new BoardPosition(3, 0), true),
				unit(ornn, new BoardPosition(3, 1), true));

		assertThatThrownBy(() -> draft().addComposition(noCover, LATER))
				.isInstanceOf(TierListRuleException.class)
				.hasMessageContaining("exactly one unit");
		assertThatThrownBy(() -> draft().addComposition(twoCovers, LATER))
				.isInstanceOf(TierListRuleException.class)
				.hasMessageContaining("exactly one unit");
	}

	@Test
	void shouldReject_whenPositionIsOutsideBoard() {
		assertThatThrownBy(() -> new BoardPosition(4, 0)).isInstanceOf(TierListRuleException.class);
		assertThatThrownBy(() -> new BoardPosition(0, 7)).isInstanceOf(TierListRuleException.class);
		assertThatThrownBy(() -> new BoardPosition(-1, 0)).isInstanceOf(TierListRuleException.class);
		assertThatThrownBy(() -> BoardPosition.of(null, 2, "Ornn"))
				.isInstanceOf(TierListRuleException.class)
				.hasMessageContaining("Ornn has no position");
	}

	@Test
	void shouldPlaceUnitsOnFullBoardAndFindCover_whenViewIsBuilt() {
		UnitView front = unitView("Ornn", 0, 6, false);
		UnitView back = unitView("Xayah", 3, 0, true);
		CompositionView view = new CompositionView(1L, "Comp", Tier.S, 1, PlayStyle.FAST_9, Difficulty.EASY, null,
				List.of(front, back));

		List<List<HexView>> board = view.board();

		assertThat(board).hasSize(BoardPosition.ROWS).allSatisfy(row -> assertThat(row).hasSize(BoardPosition.COLUMNS));
		assertThat(board.get(0).get(6).unit()).isEqualTo(front);
		assertThat(board.get(3).get(0).unit()).isEqualTo(back);
		assertThat(board.get(1).get(1).unit()).isNull();
		assertThat(view.coverUnit()).isEqualTo(back);
	}

	private static UnitContent unit(Champion champion, BoardPosition position, boolean cover) {
		return new UnitContent(champion, false, 2, List.of(), position, cover);
	}

	private static CompositionContent content(UnitContent... units) {
		return new CompositionContent("Comp", Tier.S, 1, PlayStyle.FAST_9, Difficulty.EASY, null, List.of(units));
	}

	private static UnitView unitView(String name, int row, int column, boolean cover) {
		return new UnitView(1L, name, null, 1, false, 2, List.of(), row, column, cover);
	}
}
