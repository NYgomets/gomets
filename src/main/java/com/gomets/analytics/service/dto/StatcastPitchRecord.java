package com.gomets.analytics.service.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record StatcastPitchRecord(
		LocalDate gameDate,
		int gamePk,
		short atBatNumber,
		byte pitchNumber,
		short gameYear,
		String gameType,
		long batterId,
		long pitcherId,
		String stand,
		String pThrows,
		String pitchType,
		String pitchName,
		BigDecimal releaseSpeed,
		Short releaseSpinRate,
		Byte balls,
		Byte strikes,
		Byte outsWhenUp,
		Byte inning,
		Byte zone,
		String pitchCallType,
		String description,
		String events,
		String bbType,
		BigDecimal launchSpeed,
		BigDecimal launchAngle,
		Short hitDistanceSc,
		Byte launchSpeedAngle,
		BigDecimal estimatedBa,
		BigDecimal estimatedSlg,
		BigDecimal estimatedWoba,
		BigDecimal wobaValue,
		Byte wobaDenom,
		Byte babipValue,
		Byte isoValue,
		BigDecimal deltaRunExp,
		BigDecimal batSpeed,
		BigDecimal swingLength
) {
}
