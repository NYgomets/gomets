package com.gomets.player.service.dto;

public record MlbTeamRecord(
		int teamId,
		String nameEn,
		String abbreviation,
		String teamCode,
		boolean active
) {
}
