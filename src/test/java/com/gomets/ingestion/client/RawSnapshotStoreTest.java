package com.gomets.ingestion.client;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import com.gomets.ingestion.client.RawSnapshotStore.SnapshotResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RawSnapshotStoreTest {

	@TempDir
	Path tempDir;

	@Test
	void reusesCachedSnapshotAndAtomicallyReplacesOnRefresh() throws Exception {
		RawSnapshotStore store = new RawSnapshotStore(tempDir.toString());
		AtomicInteger calls = new AtomicInteger();

		SnapshotResult first = store.loadOrFetchWithSource("2025", "sample.csv", false, () -> {
			calls.incrementAndGet();
			return "v1";
		});
		SnapshotResult cached = store.loadOrFetchWithSource("2025", "sample.csv", false, () -> {
			calls.incrementAndGet();
			return "v2";
		});
		SnapshotResult refreshed = store.loadOrFetchWithSource("2025", "sample.csv", true, () -> {
			calls.incrementAndGet();
			return "v3";
		});

		assertThat(first).isEqualTo(new SnapshotResult("v1", true));
		assertThat(cached).isEqualTo(new SnapshotResult("v1", false));
		assertThat(refreshed).isEqualTo(new SnapshotResult("v3", true));
		assertThat(calls.get()).isEqualTo(2);

		try (Stream<Path> files = Files.list(tempDir.resolve("2025"))) {
			assertThat(files.map(p -> p.getFileName().toString()).toList()).containsExactly("sample.csv");
		}
	}

	@Test
	void failedFetchLeavesNoPartialOrTempFiles() throws Exception {
		RawSnapshotStore store = new RawSnapshotStore(tempDir.toString());

		assertThatThrownBy(() -> store.loadOrFetchWithSource("2025", "broken.csv", false, () -> {
			throw new IllegalStateException("network down");
		})).isInstanceOf(IllegalStateException.class);

		assertThat(Files.exists(tempDir.resolve("2025").resolve("broken.csv"))).isFalse();
	}
}
