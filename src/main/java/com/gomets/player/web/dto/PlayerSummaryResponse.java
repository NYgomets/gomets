package com.gomets.player.web.dto;

public record PlayerSummaryResponse(
		long playerId,
		String nameEn,
		String nameKo,
		String primaryPos,
		String batSide,
		String pitchHand,
		Integer currentTeamId,
		String currentTeam,
		boolean active
) {
}
