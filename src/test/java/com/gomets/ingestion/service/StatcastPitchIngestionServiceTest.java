package com.gomets.ingestion.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

import com.gomets.analytics.service.StatcastPitchService;
import com.gomets.ingestion.client.ExternalStatsClient;
import com.gomets.ingestion.client.RawSnapshotStore;
import com.gomets.ingestion.persistence.IngestionCheckpointEntity;
import com.gomets.ingestion.persistence.IngestionCheckpointJpaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.ClassPathResource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StatcastPitchIngestionServiceTest {

	@TempDir
	Path tempDir;

	@Test
	void skipsCompletedChunksWhenResumeIsTrueAndLoadsRemainingChunks() throws IOException {
		ExternalStatsClient client = mock(ExternalStatsClient.class);
		RawSnapshotStore store = new RawSnapshotStore(tempDir.toString());
		IngestionCheckpointJpaRepository cpRepo = mock(IngestionCheckpointJpaRepository.class);
		StatcastPitchService pitchService = mock(StatcastPitchService.class);

		IngestionCheckpointEntity completed = new IngestionCheckpointEntity(
				StatcastPitchIngestionService.JOB_NAME, "2025-07-01_2025-07-03");
		completed.markCompleted(100);

		when(cpRepo.findByJobNameAndChunkKey(StatcastPitchIngestionService.JOB_NAME, "2025-07-01_2025-07-03"))
				.thenReturn(Optional.of(completed));
		when(cpRepo.findByJobNameAndChunkKey(StatcastPitchIngestionService.JOB_NAME, "2025-07-04_2025-07-06"))
				.thenReturn(Optional.empty());
		when(cpRepo.saveAndFlush(any(IngestionCheckpointEntity.class))).thenAnswer(inv -> inv.getArgument(0));
		when(client.fetchStatcastPitches(LocalDate.of(2025, 7, 4), LocalDate.of(2025, 7, 6)))
				.thenReturn(readGolden("statcast_2025_sample.csv"));
		when(pitchService.replaceDateRange(eq(LocalDate.of(2025, 7, 4)), eq(LocalDate.of(2025, 7, 6)), anyList()))
				.thenReturn(5);

		StatcastPitchIngestionService service = new StatcastPitchIngestionService(
				client, store, cpRepo, pitchService, 3, 0L);

		Map<String, Object> summary = service.ingestDateRange(
				LocalDate.of(2025, 7, 1), LocalDate.of(2025, 7, 6), false, true);

		assertThat(summary.get("chunksSkipped")).isEqualTo(1);
		assertThat(summary.get("chunksProcessed")).isEqualTo(1);
		assertThat(summary.get("rowsLoaded")).isEqualTo(5);
		verify(client, never()).fetchStatcastPitches(LocalDate.of(2025, 7, 1), LocalDate.of(2025, 7, 3));
		verify(client, times(1)).fetchStatcastPitches(LocalDate.of(2025, 7, 4), LocalDate.of(2025, 7, 6));
	}

	@Test
	void marksCheckpointFailedWhenFetchThrowsAndValidatesDateRange() {
		ExternalStatsClient client = mock(ExternalStatsClient.class);
		RawSnapshotStore store = new RawSnapshotStore(tempDir.toString());
		IngestionCheckpointJpaRepository cpRepo = mock(IngestionCheckpointJpaRepository.class);
		StatcastPitchService pitchService = mock(StatcastPitchService.class);

		IngestionCheckpointEntity cp = new IngestionCheckpointEntity(
				StatcastPitchIngestionService.JOB_NAME, "2025-07-04_2025-07-04");
		when(cpRepo.findByJobNameAndChunkKey(StatcastPitchIngestionService.JOB_NAME, "2025-07-04_2025-07-04"))
				.thenReturn(Optional.of(cp));
		when(cpRepo.saveAndFlush(any(IngestionCheckpointEntity.class))).thenAnswer(inv -> inv.getArgument(0));
		when(client.fetchStatcastPitches(any(), any())).thenThrow(new RuntimeException("429 Too Many Requests"));

		StatcastPitchIngestionService service = new StatcastPitchIngestionService(
				client, store, cpRepo, pitchService, 3, 0L);

		assertThatThrownBy(() -> service.ingestDateRange(
				LocalDate.of(2025, 7, 4), LocalDate.of(2025, 7, 4), false, false))
				.isInstanceOf(RuntimeException.class)
				.hasMessageContaining("429");
		assertThat(cp.getStatus()).isEqualTo("FAILED");
		assertThat(cp.getLastError()).contains("429");

		assertThatThrownBy(() -> service.ingestDateRange(
				LocalDate.of(2025, 7, 6), LocalDate.of(2025, 7, 4), false, false))
				.isInstanceOf(IllegalArgumentException.class);
	}

	private static String readGolden(String name) throws IOException {
		ClassPathResource resource = new ClassPathResource("golden/" + name);
		try (InputStream is = resource.getInputStream()) {
			return new String(is.readAllBytes(), StandardCharsets.UTF_8);
		}
	}
}
