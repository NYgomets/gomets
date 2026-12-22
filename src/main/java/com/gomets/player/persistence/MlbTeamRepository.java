package com.gomets.player.persistence;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.gomets.player.service.dto.MlbTeamRecord;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class MlbTeamRepository {

	private static final String UPSERT_SQL = """
			INSERT INTO mlb_teams (team_id, name_en, abbreviation, team_code, active)
			VALUES (?, ?, ?, ?, ?)
			ON DUPLICATE KEY UPDATE
				name_en = VALUES(name_en),
				abbreviation = VALUES(abbreviation),
				team_code = VALUES(team_code),
				active = VALUES(active)
			""";

	private final JdbcTemplate jdbcTemplate;
	private final JdbcClient jdbcClient;

	public MlbTeamRepository(JdbcTemplate jdbcTemplate, JdbcClient jdbcClient) {
		this.jdbcTemplate = jdbcTemplate;
		this.jdbcClient = jdbcClient;
	}

	@Transactional
	public int batchUpsert(List<MlbTeamRecord> teams) {
		if (teams.isEmpty()) {
			return 0;
		}
		jdbcTemplate.batchUpdate(UPSERT_SQL, new BatchPreparedStatementSetter() {
			@Override
			public void setValues(PreparedStatement ps, int i) throws SQLException {
				MlbTeamRecord t = teams.get(i);
				ps.setInt(1, t.teamId());
				ps.setString(2, t.nameEn());
				ps.setString(3, t.abbreviation());
				ps.setString(4, t.teamCode());
				ps.setBoolean(5, t.active());
			}

			@Override
			public int getBatchSize() {
				return teams.size();
			}
		});
		return teams.size();
	}

	public Map<Integer, String> findAbbreviationMap() {
		return jdbcClient.sql("SELECT team_id, abbreviation FROM mlb_teams")
				.query((rs, rowNum) -> Map.entry(rs.getInt("team_id"), rs.getString("abbreviation")))
				.list()
				.stream()
				.collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
	}
}
