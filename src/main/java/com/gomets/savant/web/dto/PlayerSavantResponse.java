package com.gomets.savant.web.dto;

import java.util.List;
import com.gomets.player.web.dto.PlayerSummaryResponse;

public record PlayerSavantResponse(
		PlayerSummaryResponse player,
		int year,
		List<SavantProfileGroupResponse> percentileGroups,
		SavantRawMetricsResponse rawMetrics
) {
}
