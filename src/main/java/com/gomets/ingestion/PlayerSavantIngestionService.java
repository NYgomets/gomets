package com.gomets.ingestion;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntSupplier;

import com.gomets.player.MlbTeamRepository;
import com.gomets.player.PlayerModels.MlbTeamRecord;
import com.gomets.player.PlayerModels.PlayerSourceRecord;
import com.gomets.player.PlayerModels.SavantArmStrengthRecord;
import com.gomets.player.PlayerModels.SavantOaaRecord;
import com.gomets.player.PlayerModels.SavantPercentileRecord;
import com.gomets.player.PlayerModels.SavantSprintSpeedRecord;
import com.gomets.player.PlayerModels.SeasonStatRecord;
import com.gomets.player.PlayerSeasonStatsRepository;
import com.gomets.player.PlayerUpsertService;
import com.gomets.player.SavantMetricsRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PlayerSavantIngestionService {

	private static final Logger log = LoggerFactory.getLogger(PlayerSavantIngestionService.class);

	private final ExternalStatsClient client;
	private final RawSnapshotStore snapshotStore;
	private final IngestionCheckpointJpaRepository checkpointRepository;
	private final MlbTeamRepository teamRepository;
	private final PlayerUpsertService playerUpsertService;
	private final PlayerSeasonStatsRepository seasonStatsRepository;
	private final SavantMetricsRepository savantMetricsRepository;

	public PlayerSavantIngestionService(ExternalStatsClient client,
			RawSnapshotStore snapshotStore,
			IngestionCheckpointJpaRepository checkpointRepository,
			MlbTeamRepository teamRepository,
			PlayerUpsertService playerUpsertService,
			PlayerSeasonStatsRepository seasonStatsRepository,
			SavantMetricsRepository savantMetricsRepository) {
		this.client = client;
		this.snapshotStore = snapshotStore;
		this.checkpointRepository = checkpointRepository;
		this.teamRepository = teamRepository;
		this.playerUpsertService = playerUpsertService;
		this.seasonStatsRepository = seasonStatsRepository;
		this.savantMetricsRepository = savantMetricsRepository;
	}

	public Map<String, Integer> ingestSeason(int year, boolean refresh) {
		String yearKey = String.valueOf(year);
		Map<String, Integer> counts = new LinkedHashMap<>();

		counts.put("mlb_teams", runWithCheckpoint("mlb_teams", "all", () -> {
			String json = snapshotStore.loadOrFetch("teams", "mlb_teams.json", refresh, client::fetchMlbTeams);
			List<MlbTeamRecord> teams = SeasonIngestionParsers.parseTeams(json);
			return teamRepository.batchUpsert(teams);
		}));

		Map<Integer, String> teamAbbrMap = teamRepository.findAbbreviationMap();

		counts.put("players", runWithCheckpoint("mlb_players", yearKey, () -> {
			String json = snapshotStore.loadOrFetch(yearKey, "players.json", refresh,
					() -> client.fetchMlbPlayers(year));
			List<PlayerSourceRecord> players = SeasonIngestionParsers.parsePlayers(json, teamAbbrMap);
			return playerUpsertService.upsertPlayers(players, year);
		}));

		counts.put("stats_hitting", runWithCheckpoint("mlb_stats_hitting", yearKey, () -> {
			String json = snapshotStore.loadOrFetch(yearKey, "stats_hitting.json", refresh,
					() -> client.fetchMlbSeasonStats(year, "hitting"));
			List<SeasonStatRecord> stats = SeasonIngestionParsers.parseSeasonStats(json, year, "hitting");
			return seasonStatsRepository.batchUpsert(stats);
		}));

		counts.put("stats_pitching", runWithCheckpoint("mlb_stats_pitching", yearKey, () -> {
			String json = snapshotStore.loadOrFetch(yearKey, "stats_pitching.json", refresh,
					() -> client.fetchMlbSeasonStats(year, "pitching"));
			List<SeasonStatRecord> stats = SeasonIngestionParsers.parseSeasonStats(json, year, "pitching");
			return seasonStatsRepository.batchUpsert(stats);
		}));

		counts.put("savant_pct_batter", runWithCheckpoint("savant_pct_batter", yearKey, () -> {
			String csv = snapshotStore.loadOrFetch(yearKey, "pct_batter.csv", refresh,
					() -> client.fetchSavantPercentiles(year, "batter"));
			List<SavantPercentileRecord> rows = SeasonIngestionParsers.parsePercentiles(csv, year, "batter");
			return savantMetricsRepository.batchUpsertPercentiles(rows);
		}));

		counts.put("savant_pct_pitcher", runWithCheckpoint("savant_pct_pitcher", yearKey, () -> {
			String csv = snapshotStore.loadOrFetch(yearKey, "pct_pitcher.csv", refresh,
					() -> client.fetchSavantPercentiles(year, "pitcher"));
			List<SavantPercentileRecord> rows = SeasonIngestionParsers.parsePercentiles(csv, year, "pitcher");
			return savantMetricsRepository.batchUpsertPercentiles(rows);
		}));

		counts.put("savant_sprint_speed", runWithCheckpoint("savant_sprint_speed", yearKey, () -> {
			String csv = snapshotStore.loadOrFetch(yearKey, "sprint_speed.csv", refresh,
					() -> client.fetchSavantSprintSpeed(year));
			List<SavantSprintSpeedRecord> rows = SeasonIngestionParsers.parseSprintSpeed(csv, year);
			return savantMetricsRepository.batchUpsertSprintSpeed(rows);
		}));

		counts.put("savant_oaa", runWithCheckpoint("savant_oaa", yearKey, () -> {
			String csv = snapshotStore.loadOrFetch(yearKey, "oaa.csv", refresh,
					() -> client.fetchSavantOaa(year));
			List<SavantOaaRecord> rows = SeasonIngestionParsers.parseOaa(csv, year);
			return savantMetricsRepository.batchUpsertOaa(rows);
		}));

		counts.put("savant_arm_strength", runWithCheckpoint("savant_arm_strength", yearKey, () -> {
			String csv = snapshotStore.loadOrFetch(yearKey, "arm_strength.csv", refresh,
					() -> client.fetchSavantArmStrength(year));
			List<SavantArmStrengthRecord> rows = SeasonIngestionParsers.parseArmStrength(csv, year);
			return savantMetricsRepository.batchUpsertArmStrength(rows);
		}));

		return counts;
	}

	private int runWithCheckpoint(String jobName, String chunkKey, IntSupplier task) {
		IngestionCheckpointEntity cp = checkpointRepository.findByJobNameAndChunkKey(jobName, chunkKey)
				.orElseGet(() -> new IngestionCheckpointEntity(jobName, chunkKey));
		cp.markRunning();
		cp = checkpointRepository.saveAndFlush(cp);
		long startMs = System.currentTimeMillis();
		try {
			int count = task.getAsInt();
			cp.markCompleted(count);
			checkpointRepository.saveAndFlush(cp);
			log.info("ingest job={} chunk={} status=COMPLETED rows={} elapsedMs={}",
					jobName, chunkKey, count, System.currentTimeMillis() - startMs);
			return count;
		} catch (RuntimeException ex) {
			cp.markFailed(ex.getMessage());
			checkpointRepository.saveAndFlush(cp);
			log.warn("ingest job={} chunk={} status=FAILED elapsedMs={} error={}",
					jobName, chunkKey, System.currentTimeMillis() - startMs, ex.getMessage());
			throw ex;
		}
	}
}
