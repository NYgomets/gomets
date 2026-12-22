package com.gomets.player.web;

import com.gomets.player.service.PlayerQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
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
	void outOfRangeYearOnStatsReturns400JsonInsteadOf500() throws Exception {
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
}
