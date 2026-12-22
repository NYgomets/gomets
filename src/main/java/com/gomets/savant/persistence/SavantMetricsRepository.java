package com.gomets.savant.persistence;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;
import java.util.Optional;

import com.gomets.savant.service.dto.SavantArmStrengthRecord;
import com.gomets.savant.service.dto.SavantOaaRecord;
import com.gomets.savant.service.dto.SavantPercentileRecord;
import com.gomets.savant.web.dto.SavantRawMetricsResponse;
import com.gomets.savant.service.dto.SavantSprintSpeedRecord;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class SavantMetricsRepository {

	private static final String UPSERT_PERCENTILES_SQL = """
			INSERT INTO savant_percentiles (
				player_id, game_year, player_type,
				xwoba_pct, xba_pct, xslg_pct, xiso_pct, xobp_pct,
				brl_pct, brl_percent_pct, exit_velocity_pct, max_ev_pct, hard_hit_pct,
				k_pct, bb_pct, whiff_pct, chase_pct, arm_strength_pct,
				sprint_speed_pct, oaa_pct, bat_speed_pct, squared_up_pct, swing_length_pct,
				xera_pct, fb_velocity_pct, fb_spin_pct, curve_spin_pct
			) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
			ON DUPLICATE KEY UPDATE
				xwoba_pct = VALUES(xwoba_pct),
				xba_pct = VALUES(xba_pct),
				xslg_pct = VALUES(xslg_pct),
				xiso_pct = VALUES(xiso_pct),
				xobp_pct = VALUES(xobp_pct),
				brl_pct = VALUES(brl_pct),
				brl_percent_pct = VALUES(brl_percent_pct),
				exit_velocity_pct = VALUES(exit_velocity_pct),
				max_ev_pct = VALUES(max_ev_pct),
				hard_hit_pct = VALUES(hard_hit_pct),
				k_pct = VALUES(k_pct),
				bb_pct = VALUES(bb_pct),
				whiff_pct = VALUES(whiff_pct),
				chase_pct = VALUES(chase_pct),
				arm_strength_pct = VALUES(arm_strength_pct),
				sprint_speed_pct = VALUES(sprint_speed_pct),
				oaa_pct = VALUES(oaa_pct),
				bat_speed_pct = VALUES(bat_speed_pct),
				squared_up_pct = VALUES(squared_up_pct),
				swing_length_pct = VALUES(swing_length_pct),
				xera_pct = VALUES(xera_pct),
				fb_velocity_pct = VALUES(fb_velocity_pct),
				fb_spin_pct = VALUES(fb_spin_pct),
				curve_spin_pct = VALUES(curve_spin_pct)
			""";

	private static final String UPSERT_SPRINT_SQL = """
			INSERT INTO savant_sprint_speed (
				player_id, game_year, position, team_abbr, competitive_runs, bolts, hp_to_1b, sprint_speed
			) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
			ON DUPLICATE KEY UPDATE
				position = VALUES(position),
				team_abbr = VALUES(team_abbr),
				competitive_runs = VALUES(competitive_runs),
				bolts = VALUES(bolts),
				hp_to_1b = VALUES(hp_to_1b),
				sprint_speed = VALUES(sprint_speed)
			""";

	private static final String UPSERT_OAA_SQL = """
			INSERT INTO savant_oaa (
				player_id, game_year, primary_pos, display_team_name,
				outs_above_average, fielding_runs_prevented, actual_success_rate, adj_estimated_success_rate
			) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
			ON DUPLICATE KEY UPDATE
				primary_pos = VALUES(primary_pos),
				display_team_name = VALUES(display_team_name),
				outs_above_average = VALUES(outs_above_average),
				fielding_runs_prevented = VALUES(fielding_runs_prevented),
				actual_success_rate = VALUES(actual_success_rate),
				adj_estimated_success_rate = VALUES(adj_estimated_success_rate)
			""";

	private static final String UPSERT_ARM_SQL = """
			INSERT INTO savant_arm_strength (
				player_id, game_year, primary_pos, total_throws, arm_overall, max_arm_strength
			) VALUES (?, ?, ?, ?, ?, ?)
			ON DUPLICATE KEY UPDATE
				primary_pos = VALUES(primary_pos),
				total_throws = VALUES(total_throws),
				arm_overall = VALUES(arm_overall),
				max_arm_strength = VALUES(max_arm_strength)
			""";

	private final JdbcTemplate jdbcTemplate;
	private final JdbcClient jdbcClient;

	public SavantMetricsRepository(JdbcTemplate jdbcTemplate, JdbcClient jdbcClient) {
		this.jdbcTemplate = jdbcTemplate;
		this.jdbcClient = jdbcClient;
	}

	@Transactional
	public int batchUpsertPercentiles(List<SavantPercentileRecord> records) {
		if (records.isEmpty()) {
			return 0;
		}
		jdbcTemplate.batchUpdate(UPSERT_PERCENTILES_SQL, new BatchPreparedStatementSetter() {
			@Override
			public void setValues(PreparedStatement ps, int i) throws SQLException {
				SavantPercentileRecord r = records.get(i);
				ps.setLong(1, r.playerId());
				ps.setInt(2, r.gameYear());
				ps.setString(3, r.playerType());
				setNullableTinyInt(ps, 4, r.xwobaPct());
				setNullableTinyInt(ps, 5, r.xbaPct());
				setNullableTinyInt(ps, 6, r.xslgPct());
				setNullableTinyInt(ps, 7, r.xisoPct());
				setNullableTinyInt(ps, 8, r.xobpPct());
				setNullableTinyInt(ps, 9, r.brlPct());
				setNullableTinyInt(ps, 10, r.brlPercentPct());
				setNullableTinyInt(ps, 11, r.exitVelocityPct());
				setNullableTinyInt(ps, 12, r.maxEvPct());
				setNullableTinyInt(ps, 13, r.hardHitPct());
				setNullableTinyInt(ps, 14, r.kPct());
				setNullableTinyInt(ps, 15, r.bbPct());
				setNullableTinyInt(ps, 16, r.whiffPct());
				setNullableTinyInt(ps, 17, r.chasePct());
				setNullableTinyInt(ps, 18, r.armStrengthPct());
				setNullableTinyInt(ps, 19, r.sprintSpeedPct());
				setNullableTinyInt(ps, 20, r.oaaPct());
				setNullableTinyInt(ps, 21, r.batSpeedPct());
				setNullableTinyInt(ps, 22, r.squaredUpPct());
				setNullableTinyInt(ps, 23, r.swingLengthPct());
				setNullableTinyInt(ps, 24, r.xeraPct());
				setNullableTinyInt(ps, 25, r.fbVelocityPct());
				setNullableTinyInt(ps, 26, r.fbSpinPct());
				setNullableTinyInt(ps, 27, r.curveSpinPct());
			}

			@Override
			public int getBatchSize() {
				return records.size();
			}
		});
		return records.size();
	}

	@Transactional
	public int batchUpsertSprintSpeed(List<SavantSprintSpeedRecord> records) {
		if (records.isEmpty()) {
			return 0;
		}
		jdbcTemplate.batchUpdate(UPSERT_SPRINT_SQL, new BatchPreparedStatementSetter() {
			@Override
			public void setValues(PreparedStatement ps, int i) throws SQLException {
				SavantSprintSpeedRecord r = records.get(i);
				ps.setLong(1, r.playerId());
				ps.setInt(2, r.gameYear());
				ps.setString(3, r.position());
				ps.setString(4, r.teamAbbr());
				setNullableInt(ps, 5, r.competitiveRuns());
				setNullableInt(ps, 6, r.bolts());
				ps.setBigDecimal(7, r.hpTo1b());
				ps.setBigDecimal(8, r.sprintSpeed());
			}

			@Override
			public int getBatchSize() {
				return records.size();
			}
		});
		return records.size();
	}

	@Transactional
	public int batchUpsertOaa(List<SavantOaaRecord> records) {
		if (records.isEmpty()) {
			return 0;
		}
		jdbcTemplate.batchUpdate(UPSERT_OAA_SQL, new BatchPreparedStatementSetter() {
			@Override
			public void setValues(PreparedStatement ps, int i) throws SQLException {
				SavantOaaRecord r = records.get(i);
				ps.setLong(1, r.playerId());
				ps.setInt(2, r.gameYear());
				ps.setString(3, r.primaryPos());
				ps.setString(4, r.displayTeamName());
				setNullableInt(ps, 5, r.outsAboveAverage());
				setNullableInt(ps, 6, r.fieldingRunsPrevented());
				setNullableTinyInt(ps, 7, r.actualSuccessRate());
				setNullableTinyInt(ps, 8, r.adjEstimatedSuccessRate());
			}

			@Override
			public int getBatchSize() {
				return records.size();
			}
		});
		return records.size();
	}

	@Transactional
	public int batchUpsertArmStrength(List<SavantArmStrengthRecord> records) {
		if (records.isEmpty()) {
			return 0;
		}
		jdbcTemplate.batchUpdate(UPSERT_ARM_SQL, new BatchPreparedStatementSetter() {
			@Override
			public void setValues(PreparedStatement ps, int i) throws SQLException {
				SavantArmStrengthRecord r = records.get(i);
				ps.setLong(1, r.playerId());
				ps.setInt(2, r.gameYear());
				ps.setString(3, r.primaryPos());
				setNullableInt(ps, 4, r.totalThrows());
				ps.setBigDecimal(5, r.armOverall());
				ps.setBigDecimal(6, r.maxArmStrength());
			}

			@Override
			public int getBatchSize() {
				return records.size();
			}
		});
		return records.size();
	}

	public List<SavantPercentileRecord> findPercentilesByPlayerAndYear(long playerId, int gameYear) {
		return jdbcClient.sql("""
				SELECT player_id, game_year, player_type,
				       xwoba_pct, xba_pct, xslg_pct, xiso_pct, xobp_pct,
				       brl_pct, brl_percent_pct, exit_velocity_pct, max_ev_pct, hard_hit_pct,
				       k_pct, bb_pct, whiff_pct, chase_pct, arm_strength_pct,
				       sprint_speed_pct, oaa_pct, bat_speed_pct, squared_up_pct, swing_length_pct,
				       xera_pct, fb_velocity_pct, fb_spin_pct, curve_spin_pct
				FROM savant_percentiles
				WHERE player_id = :playerId AND game_year = :gameYear
				ORDER BY player_type ASC
				""")
				.param("playerId", playerId)
				.param("gameYear", gameYear)
				.query((rs, rowNum) -> new SavantPercentileRecord(
						rs.getLong("player_id"),
						rs.getInt("game_year"),
						rs.getString("player_type"),
						getNullableInt(rs, "xwoba_pct"),
						getNullableInt(rs, "xba_pct"),
						getNullableInt(rs, "xslg_pct"),
						getNullableInt(rs, "xiso_pct"),
						getNullableInt(rs, "xobp_pct"),
						getNullableInt(rs, "brl_pct"),
						getNullableInt(rs, "brl_percent_pct"),
						getNullableInt(rs, "exit_velocity_pct"),
						getNullableInt(rs, "max_ev_pct"),
						getNullableInt(rs, "hard_hit_pct"),
						getNullableInt(rs, "k_pct"),
						getNullableInt(rs, "bb_pct"),
						getNullableInt(rs, "whiff_pct"),
						getNullableInt(rs, "chase_pct"),
						getNullableInt(rs, "arm_strength_pct"),
						getNullableInt(rs, "sprint_speed_pct"),
						getNullableInt(rs, "oaa_pct"),
						getNullableInt(rs, "bat_speed_pct"),
						getNullableInt(rs, "squared_up_pct"),
						getNullableInt(rs, "swing_length_pct"),
						getNullableInt(rs, "xera_pct"),
						getNullableInt(rs, "fb_velocity_pct"),
						getNullableInt(rs, "fb_spin_pct"),
						getNullableInt(rs, "curve_spin_pct")
				))
				.list();
	}

	/**
	 * Assembles season-scoped raw metrics from the three separated source tables via PK LEFT JOINs.
	 * Preserves historical season position (e.g. Jung Hoo Lee: 2025 CF -> 2026 RF) without mutating players.
	 */
	public Optional<SavantRawMetricsResponse> findJoinedRawMetrics(long playerId, int gameYear) {
		return jdbcClient.sql("""
				SELECT COALESCE(o.primary_pos, sp.position) AS season_position,
				       sp.sprint_speed, sp.hp_to_1b, sp.bolts,
				       o.outs_above_average, o.fielding_runs_prevented,
				       o.actual_success_rate, o.adj_estimated_success_rate,
				       a.arm_overall, a.max_arm_strength, a.total_throws
				FROM players p
				LEFT JOIN savant_sprint_speed sp ON sp.player_id = p.player_id AND sp.game_year = :gameYear
				LEFT JOIN savant_oaa o ON o.player_id = p.player_id AND o.game_year = :gameYear
				LEFT JOIN savant_arm_strength a ON a.player_id = p.player_id AND a.game_year = :gameYear
				WHERE p.player_id = :playerId
				""")
				.param("playerId", playerId)
				.param("gameYear", gameYear)
				.query((rs, rowNum) -> new SavantRawMetricsResponse(
						rs.getString("season_position"),
						rs.getBigDecimal("sprint_speed"),
						rs.getBigDecimal("hp_to_1b"),
						getNullableInt(rs, "bolts"),
						getNullableInt(rs, "outs_above_average"),
						getNullableInt(rs, "fielding_runs_prevented"),
						getNullableInt(rs, "actual_success_rate"),
						getNullableInt(rs, "adj_estimated_success_rate"),
						rs.getBigDecimal("arm_overall"),
						rs.getBigDecimal("max_arm_strength"),
						getNullableInt(rs, "total_throws")
				))
				.optional();
	}

	private static void setNullableTinyInt(PreparedStatement ps, int index, Integer value) throws SQLException {
		if (value == null) {
			ps.setNull(index, Types.TINYINT);
		} else {
			ps.setByte(index, value.byteValue());
		}
	}

	private static void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
		if (value == null) {
			ps.setNull(index, Types.INTEGER);
		} else {
			ps.setInt(index, value);
		}
	}

	private static Integer getNullableInt(java.sql.ResultSet rs, String col) throws SQLException {
		int val = rs.getInt(col);
		return rs.wasNull() ? null : val;
	}
}
