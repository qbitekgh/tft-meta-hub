package pl.kubit.tft_meta_hub.explorer;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class SampleSizeTest {

	@ParameterizedTest
	@CsvSource({
			"0, 5",       // no boards: still at least 5
			"287, 5",     // 1% would be 3 games
			"500, 5",     // exactly 1%
			"3416, 35",   // 34.16 is rounded up
			"10000, 100"})
	void shouldRequireOnePercentButAtLeastFiveGames_whenBaseIsGiven(long baseGames, long expectedMinimum) {
		assertThat(SampleSize.minimumGames(baseGames)).isEqualTo(expectedMinimum);
	}
}
