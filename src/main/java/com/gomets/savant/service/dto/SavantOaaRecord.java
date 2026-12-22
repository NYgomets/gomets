package com.gomets.savant.service.dto;

public record SavantOaaRecord(
		long playerId,
		int gameYear,
		String primaryPos,
		String displayTeamName,
		Integer outsAboveAverage,
		Integer fieldingRunsPrevented,
		Integer actualSuccessRate,
		Integer adjEstimatedSuccessRate
) {
}
