package com.gomets.player.service.dto;

public record PlayerSourceRecord(
		long playerId,
		String nameEn,
		String primaryPos,
		String batSide,
		String pitchHand,
		Integer currentTeamId,
		String currentTeam,
		boolean active
) {
}
