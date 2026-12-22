package com.gomets.analytics.persistence;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import com.gomets.analytics.service.dto.StatcastPitchRecord;
import com.gomets.ingestion.parser.StatcastPitchCsvParser;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("integration")
@SpringBootTest
@Transactional
class StatcastPitchRepositoryIntegrationTest {

	@Autowired
	private StatcastPitchRepository repository;

	@Test
	void replacesDateRangeIdempotentlyWithReal2025And2022GoldenRows() throws IOException {
		List<StatcastPitchRecord> rows2025 = StatcastPitchCsvParser.parse(readGolden("statcast_2025_sample.csv")).pitches();
		LocalDate start2025 = LocalDate.of(2025, 7, 5);
		LocalDate end2025 = LocalDate.of(2025, 7, 6);

		int first = repository.replaceDateRange(start2025, end2025, rows2025);
		int second = repository.replaceDateRange(start2025, end2025, rows2025);

		assertThat(first).isEqualTo(5);
		assertThat(second).isEqualTo(5);
		assertThat(repository.countByDateRange(start2025, end2025)).isEqualTo(5L);

		List<StatcastPitchRecord> rows2022 = StatcastPitchCsvParser.parse(readGolden("statcast_2022_sample.csv")).pitches();
		LocalDate d2022 = LocalDate.of(2022, 7, 6);
		assertThat(repository.replaceDateRange(d2022, d2022, rows2022)).isEqualTo(3);
		assertThat(repository.countByDateRange(d2022, d2022)).isEqualTo(3L);
	}

	@Test
	void rejectsDuplicatePrimaryKeyInsideSameChunk() throws IOException {
		List<StatcastPitchRecord> rows = StatcastPitchCsvParser.parse(readGolden("statcast_2025_sample.csv")).pitches();
		List<StatcastPitchRecord> duplicated = List.of(rows.getFirst(), rows.getFirst());

		assertThatThrownBy(() -> repository.replaceDateRange(
				LocalDate.of(2025, 7, 5), LocalDate.of(2025, 7, 6), duplicated))
				.isInstanceOf(org.springframework.dao.InvalidDataAccessApiUsageException.class)
				.hasCauseInstanceOf(IllegalStateException.class)
				.hasMessageContaining("Duplicate Statcast PK");
	}

	private static String readGolden(String name) throws IOException {
		ClassPathResource resource = new ClassPathResource("golden/" + name);
		try (InputStream is = resource.getInputStream()) {
			return new String(is.readAllBytes(), StandardCharsets.UTF_8);
		}
	}
}
