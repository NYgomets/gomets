package com.gomets.player.persistence;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;

import com.gomets.player.web.dto.PlayerSeasonStatResponse;
import com.gomets.player.service.dto.SeasonStatRecord;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class PlayerSeasonStatsRepository {

	private static final String UPSERT_SQL = """
			INSERT INTO player_season_stats (
				player_id, game_year, stat_group, team_id, num_teams, games_played,
				plate_appearances, at_bats, hits, home_runs, rbi, strikeouts, walks,
				avg, obp, slg, ops,
				games_started, outs_pitched, earned_runs, wins, losses, saves, holds,
				batters_faced, era, whip
			) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
			ON DUPLICATE KEY UPDATE
				team_id = VALUES(team_id),
				num_teams = VALUES(num_teams),
				games_played = VALUES(games_played),
				plate_appearances = VALUES(plate_appearances),
				at_bats = VALUES(at_bats),
				hits = VALUES(hits),
				home_runs = VALUES(home_runs),
				rbi = VALUES(rbi),
				strikeouts = VALUES(strikeouts),
				walks = VALUES(walks),
				avg = VALUES(avg),
				obp = VALUES(obp),
				slg = VALUES(slg),
				ops = VALUES(ops),
				games_started = VALUES(games_started),
				outs_pitched = VALUES(outs_pitched),
				earned_runs = VALUES(earned_runs),
				wins = VALUES(wins),
				losses = VALUES(losses),
				saves = VALUES(saves),
				holds = VALUES(holds),
				batters_faced = VALUES(batters_faced),
				era = VALUES(era),
				whip = VALUES(whip)
			""";

	private final JdbcTemplate jdbcTemplate;
	private final JdbcClient jdbcClient;

	public PlayerSeasonStatsRepository(JdbcTemplate jdbcTemplate, JdbcClient jdbcClient) {
		this.jdbcTemplate = jdbcTemplate;
		this.jdbcClient = jdbcClient;
	}

	@Transactional
	public int batchUpsert(List<SeasonStatRecord> stats) {
		if (stats.isEmpty()) {
			return 0;
		}
		jdbcTemplate.batchUpdate(UPSERT_SQL, new BatchPreparedStatementSetter() {
			@Override
			public void setValues(PreparedStatement ps, int i) throws SQLException {
				SeasonStatRecord s = stats.get(i);
				ps.setLong(1, s.playerId());
				ps.setInt(2, s.gameYear());
				ps.setString(3, s.statGroup());
				if (s.teamId() != null) {
					ps.setInt(4, s.teamId());
				} else {
					ps.setNull(4, Types.INTEGER);
				}
				ps.setInt(5, s.numTeams());
				ps.setInt(6, s.gamesPlayed());
				ps.setInt(7, s.plateAppearances());
				ps.setInt(8, s.atBats());
				ps.setInt(9, s.hits());
				ps.setInt(10, s.homeRuns());
				ps.setInt(11, s.rbi());
				ps.setInt(12, s.strikeouts());
				ps.setInt(13, s.walks());
				ps.setBigDecimal(14, s.avg());
				ps.setBigDecimal(15, s.obp());
				ps.setBigDecimal(16, s.slg());
				ps.setBigDecimal(17, s.ops());
				ps.setInt(18, s.gamesStarted());
				ps.setInt(19, s.outsPitched());
				ps.setInt(20, s.earnedRuns());
				ps.setInt(21, s.wins());
				ps.setInt(22, s.losses());
				ps.setInt(23, s.saves());
				ps.setInt(24, s.holds());
				ps.setInt(25, s.battersFaced());
				ps.setBigDecimal(26, s.era());
				ps.setBigDecimal(27, s.whip());
			}

			@Override
			public int getBatchSize() {
				return stats.size();
			}
		});
		return stats.size();
	}

	public List<PlayerSeasonStatResponse> findByPlayerAndYear(long playerId, int gameYear) {
		return jdbcClient.sql("""
				SELECT s.game_year, s.stat_group, s.team_id, t.abbreviation AS team_abbr, s.num_teams,
				       s.games_played, s.plate_appearances, s.at_bats, s.hits, s.home_runs, s.rbi,
				       s.strikeouts, s.walks, s.avg, s.obp, s.slg, s.ops,
				       s.games_started, s.outs_pitched, s.earned_runs, s.wins, s.losses,
				       s.saves, s.holds, s.batters_faced, s.era, s.whip
				FROM player_season_stats s
				LEFT JOIN mlb_teams t ON t.team_id = s.team_id
				WHERE s.player_id = :playerId AND s.game_year = :gameYear
				ORDER BY s.stat_group ASC
				""")
				.param("playerId", playerId)
				.param("gameYear", gameYear)
				.query((rs, rowNum) -> {
					int outs = rs.getInt("outs_pitched");
					String statGroup = rs.getString("stat_group");
					String ip = "pitching".equals(statGroup) ? (outs / 3) + "." + (outs % 3) : null;
					int rawTeamId = rs.getInt("team_id");
					Integer teamId = rs.wasNull() ? null : rawTeamId;
					return new PlayerSeasonStatResponse(
							rs.getInt("game_year"),
							statGroup,
							teamId,
							rs.getString("team_abbr"),
							rs.getInt("num_teams"),
							rs.getInt("games_played"),
							rs.getInt("plate_appearances"),
							rs.getInt("at_bats"),
							rs.getInt("hits"),
							rs.getInt("home_runs"),
							rs.getInt("rbi"),
							rs.getInt("strikeouts"),
							rs.getInt("walks"),
							rs.getBigDecimal("avg"),
							rs.getBigDecimal("obp"),
							rs.getBigDecimal("slg"),
							rs.getBigDecimal("ops"),
							rs.getInt("games_started"),
							outs,
							ip,
							rs.getInt("earned_runs"),
							rs.getInt("wins"),
							rs.getInt("losses"),
							rs.getInt("saves"),
							rs.getInt("holds"),
							rs.getInt("batters_faced"),
							rs.getBigDecimal("era"),
							rs.getBigDecimal("whip")
					);
				})
				.list();
	}
}
