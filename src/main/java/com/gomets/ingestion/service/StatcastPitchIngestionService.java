package com.gomets.ingestion.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;

import com.gomets.analytics.service.StatcastPitchService;
import com.gomets.ingestion.client.ExternalStatsClient;
import com.gomets.ingestion.client.RawSnapshotStore;
import com.gomets.ingestion.client.RawSnapshotStore.SnapshotResult;
import com.gomets.ingestion.parser.StatcastPitchCsvParser;
import com.gomets.ingestion.parser.StatcastPitchCsvParser.ParseResult;
import com.gomets.ingestion.persistence.IngestionCheckpointEntity;
import com.gomets.ingestion.persistence.IngestionCheckpointJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class StatcastPitchIngestionService {

	public static final String JOB_NAME = "statcast_pitches";
	static final int DEFAULT_CHUNK_DAYS = 3;
	static final int ROW_CAP_SPLIT_THRESHOLD = 35_000;

	private static final Logger log = LoggerFactory.getLogger(StatcastPitchIngestionService.class);

	private final ExternalStatsClient client;
	private final RawSnapshotStore snapshotStore;
	private final IngestionCheckpointJpaRepository checkpointRepository;
	private final StatcastPitchService statcastPitchService;
	private final int chunkDays;
	private final long requestDelayMs;

	@Autowired
	public StatcastPitchIngestionService(ExternalStatsClient client,
			RawSnapshotStore snapshotStore,
			IngestionCheckpointJpaRepository checkpointRepository,
			StatcastPitchService statcastPitchService,
			@Value("${gomets.ingestion.statcast-chunk-days:3}") int chunkDays,
			@Value("${gomets.ingestion.statcast-delay-ms:2000}") long requestDelayMs) {
		this.client = client;
		this.snapshotStore = snapshotStore;
		this.checkpointRepository = checkpointRepository;
		this.statcastPitchService = statcastPitchService;
		this.chunkDays = Math.max(1, chunkDays);
		this.requestDelayMs = Math.max(0L, requestDelayMs);
	}

	/**
	 * Backfills a full regular season covering March international openers (e.g. Tokyo/Seoul Series)
	 * through early October wrap-up games.
	 */
	public Map<String, Object> ingestSeason(int year, boolean refresh, boolean resume) {
		LocalDate start = LocalDate.of(year, 3, 15);
		LocalDate end = LocalDate.of(year, 10, 5);
		return ingestDateRange(start, end, refresh, resume);
	}

	public Map<String, Object> ingestDateRange(LocalDate start, LocalDate end, boolean refresh, boolean resume) {
		if (end.isBefore(start)) {
			throw new IllegalArgumentException("종료일(end)은 시작일(start)보다 빠를 수 없습니다.");
		}
		if (start.getYear() != end.getYear()) {
			throw new IllegalArgumentException("단일 요청은 같은 연도 범위 내에서 실행해 주세요.");
		}

		int chunksProcessed = 0;
		int chunksSkipped = 0;
		int totalRows = 0;
		int totalSkippedRows = 0;

		LocalDate cursor = start;
		while (!cursor.isAfter(end)) {
			LocalDate chunkEnd = cursor.plusDays(chunkDays - 1L);
			if (chunkEnd.isAfter(end)) {
				chunkEnd = end;
			}
			ChunkSummary summary = processChunk(cursor, chunkEnd, refresh, resume);
			chunksProcessed += summary.chunksProcessed();
			chunksSkipped += summary.chunksSkipped();
			totalRows += summary.rowsLoaded();
			totalSkippedRows += summary.rowsSkipped();
			cursor = chunkEnd.plusDays(1);
		}

		Map<String, Object> result = new LinkedHashMap<>();
		result.put("start", start.toString());
		result.put("end", end.toString());
		result.put("chunksProcessed", chunksProcessed);
		result.put("chunksSkipped", chunksSkipped);
		result.put("rowsLoaded", totalRows);
		result.put("rowsSkipped", totalSkippedRows);
		return result;
	}

	private ChunkSummary processChunk(LocalDate start, LocalDate end, boolean refresh, boolean resume) {
		String chunkKey = start + "_" + end;
		if (resume && !refresh && isCompleted(chunkKey)) {
			log.info("ingest job={} chunk={} status=SKIPPED reason=checkpoint_completed", JOB_NAME, chunkKey);
			return new ChunkSummary(0, 1, 0, 0);
		}

		IngestionCheckpointEntity cp = checkpointRepository.findByJobNameAndChunkKey(JOB_NAME, chunkKey)
				.orElseGet(() -> new IngestionCheckpointEntity(JOB_NAME, chunkKey));
		cp.markRunning();
		cp = checkpointRepository.saveAndFlush(cp);

		long startMs = System.currentTimeMillis();
		try {
			String yearDir = String.valueOf(start.getYear());
			String filename = "statcast_" + start + "_" + end + ".csv";
			SnapshotResult snapshot = snapshotStore.loadOrFetchWithSource(
					yearDir, filename, refresh, () -> client.fetchStatcastPitches(start, end));
			if (snapshot.fetched()) {
				sleepQuietly(requestDelayMs);
			}

			ParseResult parsed = StatcastPitchCsvParser.parse(snapshot.content());
			int rawRowCount = parsed.pitches().size() + parsed.skippedRows();
			if (rawRowCount >= ROW_CAP_SPLIT_THRESHOLD) {
				if (start.isBefore(end)) {
					long span = ChronoUnit.DAYS.between(start, end);
					LocalDate mid = start.plusDays(span / 2);
					log.warn("ingest job={} chunk={} status=SPLIT rows={} threshold={} mid={}",
							JOB_NAME, chunkKey, rawRowCount, ROW_CAP_SPLIT_THRESHOLD, mid);
					ChunkSummary left = processChunk(start, mid, refresh, resume);
					ChunkSummary right = processChunk(mid.plusDays(1), end, refresh, resume);
					int mergedLoaded = left.rowsLoaded() + right.rowsLoaded();
					cp.markCompleted(mergedLoaded);
					checkpointRepository.saveAndFlush(cp);
					return new ChunkSummary(
							left.chunksProcessed() + right.chunksProcessed(),
							left.chunksSkipped() + right.chunksSkipped(),
							mergedLoaded,
							left.rowsSkipped() + right.rowsSkipped());
				}
				throw new IllegalStateException(
						"Single-day Statcast chunk hit row cap guard: chunk=" + chunkKey + ", rows=" + rawRowCount);
			}

			int loaded = statcastPitchService.replaceDateRange(start, end, parsed.pitches());
			cp.markCompleted(loaded);
			checkpointRepository.saveAndFlush(cp);
			log.info("ingest job={} chunk={} status=COMPLETED source={} rows={} skipped={} elapsedMs={}",
					JOB_NAME, chunkKey, snapshot.fetched() ? "fetch" : "cache",
					loaded, parsed.skippedRows(), System.currentTimeMillis() - startMs);
			return new ChunkSummary(1, 0, loaded, parsed.skippedRows());
		} catch (RuntimeException ex) {
			cp.markFailed(ex.getMessage());
			checkpointRepository.saveAndFlush(cp);
			log.warn("ingest job={} chunk={} status=FAILED elapsedMs={} error={}",
					JOB_NAME, chunkKey, System.currentTimeMillis() - startMs, ex.getMessage());
			throw ex;
		}
	}

	private boolean isCompleted(String chunkKey) {
		return checkpointRepository.findByJobNameAndChunkKey(JOB_NAME, chunkKey)
				.map(cp -> "COMPLETED".equals(cp.getStatus()))
				.orElse(false);
	}

	private static void sleepQuietly(long delayMs) {
		if (delayMs <= 0L) {
			return;
		}
		try {
			Thread.sleep(delayMs);
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Interrupted during Statcast ingestion rate-limit delay", ex);
		}
	}

	private record ChunkSummary(int chunksProcessed, int chunksSkipped, int rowsLoaded, int rowsSkipped) {
	}
}
