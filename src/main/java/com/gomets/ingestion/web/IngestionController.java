package com.gomets.ingestion.web;

import com.gomets.ingestion.service.PlayerSavantIngestionService;

import java.util.Map;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.context.annotation.Profile;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Profile("local")
@Validated
@RestController
@RequestMapping("/api/admin/ingest")
public class IngestionController {

	private final PlayerSavantIngestionService ingestionService;

	public IngestionController(PlayerSavantIngestionService ingestionService) {
		this.ingestionService = ingestionService;
	}

	@PostMapping("/season")
	public Map<String, Object> ingestSeason(
			@RequestParam("year") @Min(2015) @Max(2030) int year,
			@RequestParam(name = "refresh", defaultValue = "false") boolean refresh) {
		Map<String, Integer> counts = ingestionService.ingestSeason(year, refresh);
		return Map.of("year", year, "refresh", refresh, "counts", counts);
	}
}
