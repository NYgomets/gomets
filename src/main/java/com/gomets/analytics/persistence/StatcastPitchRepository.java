package com.gomets.analytics.persistence;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.gomets.analytics.service.dto.StatcastPitchRecord;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class StatcastPitchRepository {

	private static final int BATCH_SIZE = 1000;

	private static final Comparator<StatcastPitchRecord> PK_ORDER = Comparator
			.comparing(StatcastPitchRecord::gameDate)
			.thenComparingInt(StatcastPitchRecord::gamePk)
			.thenComparingInt(StatcastPitchRecord::atBatNumber)
			.thenComparingInt(StatcastPitchRecord::pitchNumber);

	private static final String DELETE_RANGE_SQL =
			"DELETE FROM statcast_pitches WHERE game_date BETWEEN ? AND ?";

	private static final String INSERT_SQL = """
			INSERT INTO statcast_pitches (
				game_date, game_pk, at_bat_number, pitch_number, game_year, game_type,
				batter_id, pitcher_id, stand, p_throws, pitch_type, pitch_name,
				release_speed, release_spin_rate, balls, strikes, outs_when_up, inning,
				zone, pitch_call_type, description, events, bb_type,
				launch_speed, launch_angle, hit_distance_sc, launch_speed_angle,
				estimated_ba, estimated_slg, estimated_woba, woba_value, woba_denom,
				babip_value, iso_value, delta_run_exp, bat_speed, swing_length
			) VALUES (
				?, ?, ?, ?, ?, ?,
				?, ?, ?, ?, ?, ?,
				?, ?, ?, ?, ?, ?,
				?, ?, ?, ?, ?,
				?, ?, ?, ?,
				?, ?, ?, ?, ?,
				?, ?, ?, ?, ?
			)
			""";

	private final JdbcTemplate jdbcTemplate;
	private final JdbcClient jdbcClient;

	public StatcastPitchRepository(JdbcTemplate jdbcTemplate, JdbcClient jdbcClient) {
		this.jdbcTemplate = jdbcTemplate;
		this.jdbcClient = jdbcClient;
	}

	/**
	 * Atomically replaces all pitches inside {@code [startDate, endDate]} (inclusive).
	 * Uses date-range replacement rather than {@code game_pk} deletion to avoid wiping earlier
	 * dates of a suspended game split across two calendar days.
	 * Sorts rows by PK ascending to minimize InnoDB clustered index page splits.
	 */
	@Transactional
	public int replaceDateRange(LocalDate startDate, LocalDate endDate, List<StatcastPitchRecord> pitches) {
		jdbcTemplate.update(DELETE_RANGE_SQL, Date.valueOf(startDate), Date.valueOf(endDate));
		if (pitches.isEmpty()) {
			return 0;
		}

		List<StatcastPitchRecord> sorted = new ArrayList<>(pitches);
		sorted.sort(PK_ORDER);
		assertNoDuplicatePrimaryKeys(sorted);

		for (int from = 0; from < sorted.size(); from += BATCH_SIZE) {
			int to = Math.min(from + BATCH_SIZE, sorted.size());
			List<StatcastPitchRecord> slice = sorted.subList(from, to);
			jdbcTemplate.batchUpdate(INSERT_SQL, new BatchPreparedStatementSetter() {
				@Override
				public void setValues(PreparedStatement ps, int i) throws SQLException {
					bindPitch(ps, slice.get(i));
				}

				@Override
				public int getBatchSize() {
					return slice.size();
				}
			});
		}
		return sorted.size();
	}

	public long countByDateRange(LocalDate startDate, LocalDate endDate) {
		return jdbcClient.sql("SELECT COUNT(*) FROM statcast_pitches WHERE game_date BETWEEN :start AND :end")
				.param("start", startDate)
				.param("end", endDate)
				.query(Long.class)
				.single();
	}

	private static void assertNoDuplicatePrimaryKeys(List<StatcastPitchRecord> sorted) {
		for (int i = 1; i < sorted.size(); i++) {
			StatcastPitchRecord prev = sorted.get(i - 1);
			StatcastPitchRecord curr = sorted.get(i);
			if (PK_ORDER.compare(prev, curr) == 0) {
				throw new IllegalStateException("Duplicate Statcast PK detected: game_date=" + curr.gameDate()
						+ ", game_pk=" + curr.gamePk()
						+ ", at_bat_number=" + curr.atBatNumber()
						+ ", pitch_number=" + curr.pitchNumber());
			}
		}
	}

	private static void bindPitch(PreparedStatement ps, StatcastPitchRecord p) throws SQLException {
		ps.setDate(1, Date.valueOf(p.gameDate()));
		ps.setInt(2, p.gamePk());
		ps.setShort(3, p.atBatNumber());
		ps.setByte(4, p.pitchNumber());
		ps.setShort(5, p.gameYear());
		ps.setString(6, p.gameType());
		ps.setLong(7, p.batterId());
		ps.setLong(8, p.pitcherId());
		ps.setString(9, p.stand());
		ps.setString(10, p.pThrows());
		ps.setString(11, p.pitchType());
		ps.setString(12, p.pitchName());
		ps.setBigDecimal(13, p.releaseSpeed());
		setNullableSmallInt(ps, 14, p.releaseSpinRate());
		setNullableTinyInt(ps, 15, p.balls());
		setNullableTinyInt(ps, 16, p.strikes());
		setNullableTinyInt(ps, 17, p.outsWhenUp());
		setNullableTinyInt(ps, 18, p.inning());
		setNullableTinyInt(ps, 19, p.zone());
		ps.setString(20, p.pitchCallType());
		ps.setString(21, p.description());
		ps.setString(22, p.events());
		ps.setString(23, p.bbType());
		ps.setBigDecimal(24, p.launchSpeed());
		ps.setBigDecimal(25, p.launchAngle());
		setNullableSmallInt(ps, 26, p.hitDistanceSc());
		setNullableTinyInt(ps, 27, p.launchSpeedAngle());
		ps.setBigDecimal(28, p.estimatedBa());
		ps.setBigDecimal(29, p.estimatedSlg());
		ps.setBigDecimal(30, p.estimatedWoba());
		ps.setBigDecimal(31, p.wobaValue());
		setNullableTinyInt(ps, 32, p.wobaDenom());
		setNullableTinyInt(ps, 33, p.babipValue());
		setNullableTinyInt(ps, 34, p.isoValue());
		ps.setBigDecimal(35, p.deltaRunExp());
		ps.setBigDecimal(36, p.batSpeed());
		ps.setBigDecimal(37, p.swingLength());
	}

	private static void setNullableSmallInt(PreparedStatement ps, int index, Short value) throws SQLException {
		if (value == null) {
			ps.setNull(index, Types.SMALLINT);
		} else {
			ps.setShort(index, value);
		}
	}

	private static void setNullableTinyInt(PreparedStatement ps, int index, Byte value) throws SQLException {
		if (value == null) {
			ps.setNull(index, Types.TINYINT);
		} else {
			ps.setByte(index, value);
		}
	}
}
