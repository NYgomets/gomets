package com.gomets.ingestion.parser;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.gomets.common.util.CsvParser;
import com.gomets.player.service.dto.MlbTeamRecord;
import com.gomets.player.service.dto.PlayerSourceRecord;
import com.gomets.savant.service.dto.SavantArmStrengthRecord;
import com.gomets.savant.service.dto.SavantOaaRecord;
import com.gomets.savant.service.dto.SavantPercentileRecord;
import com.gomets.savant.service.dto.SavantSprintSpeedRecord;
import com.gomets.player.service.dto.SeasonStatRecord;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Pure stateless parsers converting live MLB Stats API JSON and Baseball Savant CSV payloads
 * into strongly typed records. Verified against 2022-2026 real responses (see ADR-001).
 */
public final class SeasonIngestionParsers {

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private SeasonIngestionParsers() {
	}

	public static List<MlbTeamRecord> parseTeams(String json) {
		JsonNode root = JSON.readTree(json);
		JsonNode teamsNode = root.path("teams");
		List<MlbTeamRecord> result = new ArrayList<>();
		for (JsonNode t : teamsNode) {
			result.add(new MlbTeamRecord(
					t.path("id").asInt(),
					textOrNull(t, "name"),
					textOrNull(t, "abbreviation"),
					textOrNull(t, "teamCode"),
					t.path("active").asBoolean(true)
			));
		}
		return result;
	}

	public static List<PlayerSourceRecord> parsePlayers(String json, Map<Integer, String> teamAbbrById) {
		JsonNode root = JSON.readTree(json);
		JsonNode people = root.path("people");
		List<PlayerSourceRecord> result = new ArrayList<>();
		for (JsonNode p : people) {
			JsonNode teamNode = p.path("currentTeam");
			Integer teamId = teamNode.hasNonNull("id") ? teamNode.path("id").asInt() : null;
			String teamAbbr = teamId != null ? teamAbbrById.get(teamId) : null;
			result.add(new PlayerSourceRecord(
					p.path("id").asLong(),
					textOrNull(p, "fullName"),
					textOrNull(p.path("primaryPosition"), "abbreviation"),
					singleCharOrNull(textOrNull(p.path("batSide"), "code")),
					singleCharOrNull(textOrNull(p.path("pitchHand"), "code")),
					teamId,
					teamAbbr,
					p.path("active").asBoolean(true)
			));
		}
		return result;
	}

	/**
	 * Parses MLB Stats API season hitting/pitching splits.
	 * Default endpoint returns one combined row per player with {@code numTeams} for traded players.
	 * If a player ever appears more than once, prefers the combined row (missing {@code team} or highest {@code numTeams}).
	 */
	public static List<SeasonStatRecord> parseSeasonStats(String json, int gameYear, String statGroup) {
		JsonNode root = JSON.readTree(json);
		JsonNode statsArr = root.path("stats");
		if (!statsArr.isArray() || statsArr.isEmpty()) {
			return List.of();
		}
		JsonNode splits = statsArr.get(0).path("splits");
		Map<Long, SeasonStatRecord> byPlayer = new java.util.LinkedHashMap<>();
		for (JsonNode split : splits) {
			long playerId = split.path("player").path("id").asLong();
			JsonNode teamNode = split.path("team");
			Integer teamId = teamNode.hasNonNull("id") ? teamNode.path("id").asInt() : null;
			int numTeams = split.hasNonNull("numTeams") ? split.path("numTeams").asInt() : 1;
			JsonNode st = split.path("stat");

			int outs = st.hasNonNull("outs") ? st.path("outs").asInt() : 0;
			SeasonStatRecord record = new SeasonStatRecord(
					playerId,
					gameYear,
					statGroup,
					teamId,
					numTeams,
					st.path("gamesPlayed").asInt(0),
					st.path("plateAppearances").asInt(0),
					st.path("atBats").asInt(0),
					st.path("hits").asInt(0),
					st.path("homeRuns").asInt(0),
					st.path("rbi").asInt(0),
					st.path("strikeOuts").asInt(0),
					st.path("baseOnBalls").asInt(0),
					decimalOrNull(textOrNull(st, "avg")),
					decimalOrNull(textOrNull(st, "obp")),
					decimalOrNull(textOrNull(st, "slg")),
					decimalOrNull(textOrNull(st, "ops")),
					st.path("gamesStarted").asInt(0),
					outs,
					st.path("earnedRuns").asInt(0),
					st.path("wins").asInt(0),
					st.path("losses").asInt(0),
					st.path("saves").asInt(0),
					st.path("holds").asInt(0),
					st.path("battersFaced").asInt(0),
					decimalOrNull(textOrNull(st, "era")),
					decimalOrNull(textOrNull(st, "whip"))
			);

			SeasonStatRecord prev = byPlayer.get(playerId);
			if (prev == null || shouldPreferCombined(prev, record)) {
				byPlayer.put(playerId, record);
			}
		}
		return new ArrayList<>(byPlayer.values());
	}

	private static boolean shouldPreferCombined(SeasonStatRecord existing, SeasonStatRecord candidate) {
		if (candidate.teamId() == null && existing.teamId() != null) {
			return true;
		}
		return candidate.numTeams() > existing.numTeams();
	}

	public static List<SavantPercentileRecord> parsePercentiles(String csv, int gameYear, String playerType) {
		List<Map<String, String>> rows = CsvParser.parse(csv);
		List<SavantPercentileRecord> result = new ArrayList<>(rows.size());
		for (Map<String, String> row : rows) {
			Long playerId = longOrNull(row.get("player_id"));
			if (playerId == null) {
				continue;
			}
			result.add(new SavantPercentileRecord(
					playerId,
					gameYear,
					playerType,
					intOrNull(row.get("xwoba")),
					intOrNull(row.get("xba")),
					intOrNull(row.get("xslg")),
					intOrNull(row.get("xiso")),
					intOrNull(row.get("xobp")),
					intOrNull(row.get("brl")),
					intOrNull(row.get("brl_percent")),
					intOrNull(row.get("exit_velocity")),
					intOrNull(row.get("max_ev")),
					intOrNull(row.get("hard_hit_percent")),
					intOrNull(row.get("k_percent")),
					intOrNull(row.get("bb_percent")),
					intOrNull(row.get("whiff_percent")),
					intOrNull(row.get("chase_percent")),
					intOrNull(row.get("arm_strength")),
					intOrNull(row.get("sprint_speed")),
					intOrNull(row.get("oaa")),
					intOrNull(row.get("bat_speed")),
					intOrNull(row.get("squared_up_rate")),
					intOrNull(row.get("swing_length")),
					intOrNull(row.get("xera")),
					intOrNull(row.get("fb_velocity")),
					intOrNull(row.get("fb_spin")),
					intOrNull(row.get("curve_spin"))
			));
		}
		return result;
	}

	public static List<SavantSprintSpeedRecord> parseSprintSpeed(String csv, int gameYear) {
		List<Map<String, String>> rows = CsvParser.parse(csv);
		List<SavantSprintSpeedRecord> result = new ArrayList<>(rows.size());
		for (Map<String, String> row : rows) {
			Long playerId = longOrNull(row.get("player_id"));
			if (playerId == null) {
				continue;
			}
			result.add(new SavantSprintSpeedRecord(
					playerId,
					gameYear,
					blankToNull(row.get("position")),
					blankToNull(row.get("team")),
					intOrNull(row.get("competitive_runs")),
					intOrNull(row.get("bolts")),
					decimalOrNull(row.get("hp_to_1b")),
					decimalOrNull(row.get("sprint_speed"))
			));
		}
		return result;
	}

	public static List<SavantOaaRecord> parseOaa(String csv, int gameYear) {
		List<Map<String, String>> rows = CsvParser.parse(csv);
		List<SavantOaaRecord> result = new ArrayList<>(rows.size());
		for (Map<String, String> row : rows) {
			Long playerId = longOrNull(row.get("player_id"));
			if (playerId == null) {
				continue;
			}
			result.add(new SavantOaaRecord(
					playerId,
					gameYear,
					blankToNull(row.get("primary_pos_formatted")),
					blankToNull(row.get("display_team_name")),
					intOrNull(row.get("outs_above_average")),
					intOrNull(row.get("fielding_runs_prevented")),
					percentIntOrNull(row.get("actual_success_rate_formatted")),
					percentIntOrNull(row.get("adj_estimated_success_rate_formatted"))
			));
		}
		return result;
	}

	public static List<SavantArmStrengthRecord> parseArmStrength(String csv, int gameYear) {
		List<Map<String, String>> rows = CsvParser.parse(csv);
		List<SavantArmStrengthRecord> result = new ArrayList<>(rows.size());
		for (Map<String, String> row : rows) {
			Long playerId = longOrNull(row.get("player_id"));
			if (playerId == null) {
				continue;
			}
			result.add(new SavantArmStrengthRecord(
					playerId,
					gameYear,
					blankToNull(row.get("primary_position")),
					intOrNull(row.get("total_throws")),
					decimalOrNull(row.get("arm_overall")),
					decimalOrNull(row.get("max_arm_strength"))
			));
		}
		return result;
	}

	private static String textOrNull(JsonNode node, String field) {
		if (node == null || node.isMissingNode() || !node.hasNonNull(field)) {
			return null;
		}
		String val = node.path(field).asString();
		return val == null || val.isBlank() ? null : val.trim();
	}

	private static String singleCharOrNull(String value) {
		return value != null && value.length() == 1 ? value : null;
	}

	private static String blankToNull(String value) {
		if (value == null || value.isBlank() || "NA".equalsIgnoreCase(value.trim())) {
			return null;
		}
		return value.trim();
	}

	private static Long longOrNull(String value) {
		String clean = blankToNull(value);
		if (clean == null) {
			return null;
		}
		try {
			return Long.parseLong(clean);
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	private static Integer intOrNull(String value) {
		String clean = blankToNull(value);
		if (clean == null) {
			return null;
		}
		try {
			return Integer.parseInt(clean);
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	private static Integer percentIntOrNull(String value) {
		String clean = blankToNull(value);
		if (clean == null) {
			return null;
		}
		String stripped = clean.endsWith("%") ? clean.substring(0, clean.length() - 1).trim() : clean;
		if (stripped.isEmpty()) {
			return null;
		}
		try {
			return Integer.parseInt(stripped);
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	private static BigDecimal decimalOrNull(String value) {
		String clean = blankToNull(value);
		if (clean == null || "-.--".equals(clean) || ".---".equals(clean) || "INF".equalsIgnoreCase(clean)) {
			return null;
		}
		try {
			return new BigDecimal(clean);
		} catch (NumberFormatException ex) {
			return null;
		}
	}
}
