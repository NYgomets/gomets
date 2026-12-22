package com.gomets.ingestion.web;

import com.gomets.ingestion.service.PlayerSavantIngestionService;
import com.gomets.ingestion.service.StatcastPitchIngestionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(IngestionController.class)
@ActiveProfiles("prod")
class IngestionControllerProdGuardTest {

	@Autowired
	private ApplicationContext context;

	@MockitoBean
	private PlayerSavantIngestionService ingestionService;

	@MockitoBean
	private StatcastPitchIngestionService statcastIngestionService;

	@Test
	void ingestionControllerIsNotRegisteredInProdProfile() {
		assertThat(context.getBeansOfType(IngestionController.class)).isEmpty();
	}
}

@WebMvcTest(IngestionController.class)
@ActiveProfiles("local")
class IngestionControllerLocalValidationTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private PlayerSavantIngestionService ingestionService;

	@MockitoBean
	private StatcastPitchIngestionService statcastIngestionService;

	@Test
	void outOfRangeYearOnIngestReturns400InLocalProfile() throws Exception {
		mockMvc.perform(post("/api/admin/ingest/season").param("year", "1900"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("BAD_REQUEST"));

		mockMvc.perform(post("/api/admin/ingest/statcast").param("year", "2099"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("BAD_REQUEST"));
	}
}
