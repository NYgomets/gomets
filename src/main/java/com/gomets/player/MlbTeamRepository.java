package com.gomets.player;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.gomets.player.PlayerModels.MlbTeamRecord;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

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

	public int batchUpsert(List<MlbTeamRecord> teams) {
		if (teams.isEmpty()) {
			return 0;
		}
		jdbcTemplate.batchUpdate(UPSERT_SQL, teams, 100, (ps, t) -> {
			ps.setInt(1, t.teamId());
			ps.setString(2, t.nameEn());
			ps.setString(3, t.abbreviation());
			ps.setString(4, t.teamCode());
			ps.setBoolean(5, t.active());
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
