package com.gomets.ingestion.web;

import java.time.LocalDate;
import java.util.Map;

import com.gomets.ingestion.service.PlayerSavantIngestionService;
import com.gomets.ingestion.service.StatcastPitchIngestionService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.context.annotation.Profile;
import org.springframework.format.annotation.DateTimeFormat;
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
	private final StatcastPitchIngestionService statcastIngestionService;

	public IngestionController(PlayerSavantIngestionService ingestionService,
			StatcastPitchIngestionService statcastIngestionService) {
		this.ingestionService = ingestionService;
		this.statcastIngestionService = statcastIngestionService;
	}

	@PostMapping("/season")
	public Map<String, Object> ingestSeason(
			@RequestParam("year") @Min(2015) @Max(2030) int year,
			@RequestParam(name = "refresh", defaultValue = "false") boolean refresh) {
		Map<String, Integer> counts = ingestionService.ingestSeason(year, refresh);
		return Map.of("year", year, "refresh", refresh, "counts", counts);
	}

	@PostMapping("/statcast")
	public Map<String, Object> ingestStatcastSeason(
			@RequestParam("year") @Min(2015) @Max(2030) int year,
			@RequestParam(name = "refresh", defaultValue = "false") boolean refresh,
			@RequestParam(name = "resume", defaultValue = "true") boolean resume) {
		return statcastIngestionService.ingestSeason(year, refresh, resume);
	}

	@PostMapping("/statcast/range")
	public Map<String, Object> ingestStatcastRange(
			@RequestParam("start") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
			@RequestParam("end") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
			@RequestParam(name = "refresh", defaultValue = "false") boolean refresh,
			@RequestParam(name = "resume", defaultValue = "false") boolean resume) {
		return statcastIngestionService.ingestDateRange(start, end, refresh, resume);
	}
}
