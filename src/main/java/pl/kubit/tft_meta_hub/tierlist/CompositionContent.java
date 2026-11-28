package pl.kubit.tft_meta_hub.tierlist;

import pl.kubit.tft_meta_hub.gamedata.Champion;
import pl.kubit.tft_meta_hub.gamedata.Item;

import java.util.List;

/**
 * Everything a composition consists of, with champions and items already loaded from the database.
 * Passed to {@link TierList} when a composition is added or changed; the entity validates it.
 * The place inside the tier is not part of it: the tier list decides it (new compositions go to the end of the tier,
 * the admin reorders them by dragging).
 */
public record CompositionContent(String name,
								 Tier tier,
								 PlayStyle playStyle,
								 Difficulty difficulty,
								 String tips,
								 List<UnitContent> units) {

	/**
	 * @param cover true for the one unit whose portrait is the big picture of the composition card
	 */
	public record UnitContent(Champion champion, int starLevel, List<Item> items,
							  BoardPosition position, boolean cover) {
	}
}
