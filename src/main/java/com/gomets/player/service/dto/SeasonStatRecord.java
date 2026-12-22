package com.gomets.player.service.dto;

import java.math.BigDecimal;

public record SeasonStatRecord(
		long playerId,
		int gameYear,
		String statGroup,
		Integer teamId,
		int numTeams,
		int gamesPlayed,
		int plateAppearances,
		int atBats,
		int hits,
		int homeRuns,
		int rbi,
		int strikeouts,
		int walks,
		BigDecimal avg,
		BigDecimal obp,
		BigDecimal slg,
		BigDecimal ops,
		int gamesStarted,
		int outsPitched,
		int earnedRuns,
		int wins,
		int losses,
		int saves,
		int holds,
		int battersFaced,
		BigDecimal era,
		BigDecimal whip
) {
}
