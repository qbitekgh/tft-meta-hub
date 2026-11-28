package pl.kubit.tft_meta_hub.explorer;

/**
 * Rows with very few games say nothing reliable: one lucky win gives an average placement of 1.0.
 * Instead of asking the user for a minimum, the explorer hides rows below a share of the boards the row
 * is compared with, but never asks for fewer than {@value #MIN_GAMES} games, so items that are really
 * played on a unit stay visible even when the unit itself is rare.
 */
final class SampleSize {

	static final double MIN_SHARE = 0.01;
	static final long MIN_GAMES = 5;

	private SampleSize() {
	}

	/** @param baseGames boards a row is compared with, e.g. all selected boards or the boards with the item holder */
	static long minimumGames(long baseGames) {
		return Math.max(MIN_GAMES, (long) Math.ceil(baseGames * MIN_SHARE));
	}
}
