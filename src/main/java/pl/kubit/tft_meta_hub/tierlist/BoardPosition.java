package pl.kubit.tft_meta_hub.tierlist;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * A hex of the board as the player sees it in the game: 4 rows of 7 hexes, row 0 is the front line
 * (closest to the enemy) and row 3 the back line. Odd rows are drawn shifted by half a hex.
 * <p>
 * A value object: it has no identity of its own and is stored in the columns of the unit that stands on it.
 */
@Embeddable
public record BoardPosition(@Column(name = "board_row") int row, @Column(name = "board_column") int column) {

	public static final int ROWS = 4;
	public static final int COLUMNS = 7;

	public BoardPosition {
		if (row < 0 || row >= ROWS || column < 0 || column >= COLUMNS) {
			throw new TierListRuleException("Board position (" + row + ", " + column + ") is outside the "
					+ ROWS + " x " + COLUMNS + " board.");
		}
	}

	/** For form input, where a value may be missing. */
	static BoardPosition of(Integer row, Integer column, String championName) {
		if (row == null || column == null) {
			throw new TierListRuleException(championName + " has no position on the board.");
		}
		return new BoardPosition(row, column);
	}
}
