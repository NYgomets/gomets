package com.gomets.player;

import java.math.BigDecimal;
import java.util.List;

public final class PlayerModels {

	private PlayerModels() {
	}

	public record MlbTeamRecord(
			int teamId,
			String nameEn,
			String abbreviation,
			String teamCode,
			boolean active
	) {
	}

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

	public record SavantPercentileRecord(
			long playerId,
			int gameYear,
			String playerType,
			Integer xwobaPct,
			Integer xbaPct,
			Integer xslgPct,
			Integer xisoPct,
			Integer xobpPct,
			Integer brlPct,
			Integer brlPercentPct,
			Integer exitVelocityPct,
			Integer maxEvPct,
			Integer hardHitPct,
			Integer kPct,
			Integer bbPct,
			Integer whiffPct,
			Integer chasePct,
			Integer armStrengthPct,
			Integer sprintSpeedPct,
			Integer oaaPct,
			Integer batSpeedPct,
			Integer squaredUpPct,
			Integer swingLengthPct,
			Integer xeraPct,
			Integer fbVelocityPct,
			Integer fbSpinPct,
			Integer curveSpinPct
	) {
	}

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

	public record SavantArmStrengthRecord(
			long playerId,
			int gameYear,
			String primaryPos,
			Integer totalThrows,
			BigDecimal armOverall,
			BigDecimal maxArmStrength
	) {
	}

	// API response DTOs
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

	public record SavantMetricEntry(
			String code,
			String labelKo,
			String descriptionKo,
			Integer percentile
	) {
	}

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

	public record SavantProfileGroupResponse(
			String playerType,
			List<SavantMetricEntry> metrics
	) {
	}

	public record PlayerSavantResponse(
			PlayerSummaryResponse player,
			int year,
			List<SavantProfileGroupResponse> percentileGroups,
			SavantRawMetricsResponse rawMetrics
	) {
	}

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

	public record PlayerStatsResponse(
			PlayerSummaryResponse player,
			int year,
			List<PlayerSeasonStatResponse> stats
	) {
	}
}
