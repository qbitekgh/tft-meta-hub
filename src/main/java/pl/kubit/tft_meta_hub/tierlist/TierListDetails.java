package pl.kubit.tft_meta_hub.tierlist;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * A tier list with all compositions (in display order), as read-only data for views.
 *
 * @param editable  false for archived tier lists
 * @param deletable true only for drafts
 */
public record TierListDetails(long id,
							  String title,
							  String patch,
							  int setNumber,
							  TierListStatus status,
							  Instant publishedAt,
							  Instant updatedAt,
							  boolean editable,
							  boolean deletable,
							  List<CompositionView> compositions) {

	/** Compositions of one tier in their order, for the drag and drop view of the admin panel. */
	public List<CompositionView> compositionsIn(Tier tier) {
		return compositions.stream()
				.filter(composition -> composition.tier() == tier)
				.toList();
	}

	public record CompositionView(long id,
								  String name,
								  Tier tier,
								  int position,
								  PlayStyle playStyle,
								  Difficulty difficulty,
								  String tips,
								  List<UnitView> units) {

		/** The unit chosen as the picture of the composition; the first unit for safety if none is marked. */
		public UnitView coverUnit() {
			return units.stream()
					.filter(UnitView::cover)
					.findFirst()
					.orElse(units.isEmpty() ? null : units.getFirst());
		}

		/** The whole 4 x 7 board, row by row, with the unit on each hex or null for an empty hex. */
		public List<List<HexView>> board() {
			Map<BoardPosition, UnitView> byPosition = units.stream()
					.collect(Collectors.toMap(unit -> new BoardPosition(unit.row(), unit.column()), Function.identity()));
			return IntStream.range(0, BoardPosition.ROWS)
					.mapToObj(row -> IntStream.range(0, BoardPosition.COLUMNS)
							.mapToObj(column -> new HexView(row, column,
									byPosition.get(new BoardPosition(row, column))))
							.toList())
					.toList();
		}
	}

	/** One hex of the board; {@code unit} is null when the hex is empty. */
	public record HexView(int row, int column, UnitView unit) {
	}

	public record UnitView(long championId,
						   String championName,
						   String championIconUrl,
						   int cost,
						   int starLevel,
						   List<ItemView> items,
						   int row,
						   int column,
						   boolean cover) {
	}

	public record ItemView(long id, String name, String iconUrl) {
	}
}
