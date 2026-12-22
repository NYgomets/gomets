package com.gomets.savant.service.dto;

import java.math.BigDecimal;

public record SavantSprintSpeedRecord(
		long playerId,
		int gameYear,
		String position,
		String teamAbbr,
		Integer competitiveRuns,
		Integer bolts,
		BigDecimal hpTo1b,
		BigDecimal sprintSpeed
) {
}
