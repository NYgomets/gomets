package com.gomets.savant.service.dto;

import java.math.BigDecimal;

public record SavantArmStrengthRecord(
		long playerId,
		int gameYear,
		String primaryPos,
		Integer totalThrows,
		BigDecimal armOverall,
		BigDecimal maxArmStrength
) {
}
