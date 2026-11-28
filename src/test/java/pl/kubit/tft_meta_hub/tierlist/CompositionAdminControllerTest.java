package pl.kubit.tft_meta_hub.tierlist;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pl.kubit.tft_meta_hub.gamedata.ItemCategory;
import pl.kubit.tft_meta_hub.security.SecurityConfig;
import pl.kubit.tft_meta_hub.tierlist.CompositionForm.UnitForm;
import pl.kubit.tft_meta_hub.tierlist.CompositionFormOptions.ChampionOption;
import pl.kubit.tft_meta_hub.tierlist.CompositionFormOptions.ItemOption;

import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(CompositionAdminController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "ADMIN")
class CompositionAdminControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private TierListService tierListService;

	@BeforeEach
	void setUp() {
		Map<ItemCategory, List<ItemOption>> items = new EnumMap<>(ItemCategory.class);
		items.put(ItemCategory.COMPLETED, List.of(new ItemOption(20L, "Guinsoo's Rageblade", "https://cdn.test/guinsoo.png")));
		given(tierListService.getCompositionFormOptions(5L)).willReturn(new CompositionFormOptions(5L, "Patch 18.1", 18,
				List.of(new ChampionOption(10L, "Xayah", 1, "https://cdn.test/xayah.png"), new ChampionOption(11L, "Ornn", 1, null)), items));
	}

	@Test
	void shouldRenderEmptyBoardAndPalette_whenOpeningNewCompositionForm() throws Exception {
		mockMvc.perform(get("/admin/tierlists/5/compositions/new"))
				.andExpect(status().isOk())
				.andExpect(view().name(CompositionAdminController.FORM_VIEW))
				// all 28 hexes are drop targets, from row 0 column 0 to row 3 column 6
				.andExpect(content().string(containsString("data-row=\"0\" data-column=\"0\"")))
				.andExpect(content().string(containsString("data-row=\"3\" data-column=\"6\"")))
				.andExpect(content().string(containsString("data-champion-id=\"10\" data-name=\"Xayah\" data-cost=\"1\"")))
				.andExpect(content().string(containsString("data-item-id=\"20\" data-name=\"Guinsoo&#39;s Rageblade\"")))
				.andExpect(content().string(containsString("/js/composition-editor.js")))
				.andExpect(content().string(not(containsString("name=\"units[0].championId\""))));
	}

	@Test
	void shouldBindUnitRowsAndRedirect_whenFormIsValid() throws Exception {
		mockMvc.perform(post("/admin/tierlists/5/compositions").with(csrf())
						.param("name", "Fae Xayah")
						.param("tier", "S")
						.param("playStyle", "REROLL_1_COST")
						.param("difficulty", "EASY")
						.param("tips", "Roll at level 5.")
						.param("units[0].championId", "10")
						.param("units[0].starLevel", "3")
						.param("units[0].cover", "true")
						.param("units[0].boardRow", "3")
						.param("units[0].boardColumn", "6")
						.param("units[0].itemIds[0]", "20")
						.param("units[0].itemIds[1]", "")
						.param("units[0].itemIds[2]", "20")
						.param("units[1].championId", "")
						.param("units[1].starLevel", "2"))
				.andExpect(redirectedUrl("/admin/tierlists/5"));

		ArgumentCaptor<CompositionForm> captor = ArgumentCaptor.forClass(CompositionForm.class);
		then(tierListService).should().addComposition(eq(5L), captor.capture());
		CompositionForm form = captor.getValue();
		assertThat(form.getTier()).isEqualTo(Tier.S);
		assertThat(form.selectedUnits()).hasSize(1);
		UnitForm unit = form.selectedUnits().getFirst();
		assertThat(unit.getChampionId()).isEqualTo(10L);
		assertThat(unit.isCover()).isTrue();
		assertThat(unit.getStarLevel()).isEqualTo(3);
		assertThat(unit.getBoardRow()).isEqualTo(3);
		assertThat(unit.getBoardColumn()).isEqualTo(6);
		assertThat(unit.selectedItemIds()).containsExactly(20L, 20L);
	}

	@Test
	void shouldRerenderFormWithErrors_whenRequiredFieldsAreMissing() throws Exception {
		mockMvc.perform(post("/admin/tierlists/5/compositions").with(csrf())
						.param("name", "")
						.param("units[0].championId", "10")
						.param("units[0].starLevel", "2")
						.param("units[0].boardRow", "1")
						.param("units[0].boardColumn", "4"))
				.andExpect(status().isOk())
				.andExpect(view().name(CompositionAdminController.FORM_VIEW))
				.andExpect(model().attributeHasFieldErrors("compositionForm", "name", "tier", "playStyle", "difficulty"))
				// the unit that was sent is put back on the board
				.andExpect(content().string(containsString("data-champion-id=\"10\" data-row=\"1\" data-column=\"4\"")));

		then(tierListService).should(never()).addComposition(anyLong(), any());
	}

	@Test
	void shouldShowRuleMessage_whenDomainRejectsComposition() throws Exception {
		willThrow(new TierListRuleException("A composition must have between 1 and 10 units, but has 0."))
				.given(tierListService).addComposition(eq(5L), any());

		mockMvc.perform(post("/admin/tierlists/5/compositions").with(csrf())
						.param("name", "Empty")
						.param("tier", "A")
						.param("playStyle", "FLEX")
						.param("difficulty", "HARD"))
				.andExpect(status().isOk())
				.andExpect(view().name(CompositionAdminController.FORM_VIEW))
				.andExpect(content().string(containsString("A composition must have between 1 and 10 units, but has 0.")));
	}

	@Test
	void shouldMoveCompositionAndReturnToTierList_whenDroppedInOtherTier() throws Exception {
		mockMvc.perform(post("/admin/tierlists/5/compositions/move").with(csrf())
						.param("compositionId", "7")
						.param("tier", "A")
						.param("position", "2"))
				.andExpect(redirectedUrl("/admin/tierlists/5"));

		then(tierListService).should().moveComposition(5L, 7L, Tier.A, 2);
	}

	@Test
	void shouldShowError_whenMoveIsRejected() throws Exception {
		willThrow(new TierListRuleException("An archived tier list cannot be changed. Copy it to a new patch instead."))
				.given(tierListService).moveComposition(5L, 7L, Tier.S, 1);

		mockMvc.perform(post("/admin/tierlists/5/compositions/move").with(csrf())
						.param("compositionId", "7")
						.param("tier", "S")
						.param("position", "1"))
				.andExpect(redirectedUrl("/admin/tierlists/5"))
				.andExpect(flash().attribute(TierListAdminController.ERROR_MESSAGE,
						"An archived tier list cannot be changed. Copy it to a new patch instead."));
	}

	@Test
	void shouldPrefillForm_whenEditingExistingComposition() throws Exception {
		var guinsoo = new TierListDetails.ItemView(20L, "Guinsoo's Rageblade", null);
		var xayah = new TierListDetails.UnitView(10L, "Xayah", null, 1, 3, List.of(guinsoo), 2, 5, true);
		var composition = new TierListDetails.CompositionView(1L, "Fae Xayah", Tier.S, 1, PlayStyle.REROLL_1_COST,
				Difficulty.EASY, "Tips", List.of(xayah));
		given(tierListService.getDetails(5L)).willReturn(new TierListDetails(5L, "Patch 18.1", "18.1", 18,
				TierListStatus.DRAFT, null, Instant.parse("2026-11-25T12:00:00Z"), true, true, List.of(composition)));

		mockMvc.perform(get("/admin/tierlists/5/compositions/1/edit"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("value=\"Fae Xayah\"")))
				.andExpect(content().string(containsString("data-champion-id=\"10\" data-row=\"2\" data-column=\"5\" "
						+ "data-stars=\"3\" data-cover=\"true\" data-items=\"20\"")));
	}
}
