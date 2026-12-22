package com.gomets.player;

import java.util.List;

import com.gomets.player.PlayerModels.PlayerSavantResponse;
import com.gomets.player.PlayerModels.PlayerStatsResponse;
import com.gomets.player.PlayerModels.PlayerSummaryResponse;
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
public class PlayerController {

	private final PlayerQueryService playerQueryService;

	public PlayerController(PlayerQueryService playerQueryService) {
		this.playerQueryService = playerQueryService;
	}

	@GetMapping
	public List<PlayerSummaryResponse> searchPlayers(
			@RequestParam("q") String query,
			@RequestParam(name = "limit", defaultValue = "20") int limit) {
		return playerQueryService.searchPlayers(query, limit);
	}

	@GetMapping("/{playerId}/savant")
	public PlayerSavantResponse getSavantProfile(
			@PathVariable("playerId") long playerId,
			@RequestParam("year") @Min(2015) @Max(2030) int year) {
		return playerQueryService.getSavantProfile(playerId, year);
	}

	@GetMapping("/{playerId}/stats")
	public PlayerStatsResponse getSeasonStats(
			@PathVariable("playerId") long playerId,
			@RequestParam("year") @Min(2015) @Max(2030) int year) {
		return playerQueryService.getSeasonStats(playerId, year);
	}
}
