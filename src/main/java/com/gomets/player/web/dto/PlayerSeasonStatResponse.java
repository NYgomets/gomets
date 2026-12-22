package com.gomets.player.web.dto;

import java.math.BigDecimal;

public record PlayerSeasonStatResponse(
		int gameYear,
		String statGroup,
		Integer teamId,
		String teamAbbr,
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
		String inningsPitched,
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
