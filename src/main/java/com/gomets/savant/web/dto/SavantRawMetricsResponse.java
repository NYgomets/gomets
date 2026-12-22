package com.gomets.savant.web.dto;

import java.math.BigDecimal;

public record SavantRawMetricsResponse(
		String seasonPosition,
		BigDecimal sprintSpeedFts,
		BigDecimal hpTo1bSec,
		Integer bolts,
		Integer outsAboveAverage,
		Integer fieldingRunsPrevented,
		Integer actualSuccessRatePct,
		Integer adjEstimatedSuccessRatePct,
		BigDecimal armOverallMph,
		BigDecimal maxArmStrengthMph,
		Integer totalThrows
) {
}
