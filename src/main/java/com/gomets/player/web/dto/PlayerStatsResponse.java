package com.gomets.player.web.dto;

import java.util.List;

public record PlayerStatsResponse(
		PlayerSummaryResponse player,
		int year,
		List<PlayerSeasonStatResponse> stats
) {
}
