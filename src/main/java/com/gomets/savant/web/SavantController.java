package com.gomets.savant.web;

import com.gomets.savant.service.SavantQueryService;
import com.gomets.savant.web.dto.PlayerSavantResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/players")
public class SavantController {

	private final SavantQueryService savantQueryService;

	public SavantController(SavantQueryService savantQueryService) {
		this.savantQueryService = savantQueryService;
	}

	@GetMapping("/{playerId}/savant")
	public PlayerSavantResponse getSavantProfile(
			@PathVariable("playerId") long playerId,
			@RequestParam("year") @Min(2015) @Max(2030) int year) {
		return savantQueryService.getSavantProfile(playerId, year);
	}
}
