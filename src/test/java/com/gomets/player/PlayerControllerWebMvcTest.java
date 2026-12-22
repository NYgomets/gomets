package com.gomets.player;

import com.gomets.common.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PlayerController.class)
class PlayerControllerWebMvcTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private PlayerQueryService playerQueryService;

	@Test
	void outOfRangeYearReturns400JsonInsteadOf500() throws Exception {
		mockMvc.perform(get("/api/players/808982/savant").param("year", "1900"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("BAD_REQUEST"))
				.andExpect(jsonPath("$.message").isNotEmpty());

		mockMvc.perform(get("/api/players/808982/stats").param("year", "2099"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("BAD_REQUEST"));
	}

	@Test
	void missingQueryParamReturnsConsistent400Json() throws Exception {
		mockMvc.perform(get("/api/players"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("BAD_REQUEST"))
				.andExpect(jsonPath("$.message", containsString("q")));
	}

	@Test
	void nonNumericPlayerIdReturns400WithoutLeakingInternalExceptionMessage() throws Exception {
		mockMvc.perform(get("/api/players/abc/savant").param("year", "2025"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("BAD_REQUEST"))
				.andExpect(jsonPath("$.message", not(containsString("For input string"))));
	}

	@Test
	void unknownPlayerReturns404Json() throws Exception {
		given(playerQueryService.getSavantProfile(999999999L, 2025))
				.willThrow(new NotFoundException("선수를 찾을 수 없습니다: playerId=999999999"));

		mockMvc.perform(get("/api/players/999999999/savant").param("year", "2025"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.error").value("NOT_FOUND"));
	}
}
