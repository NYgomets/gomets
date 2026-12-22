package com.gomets.ingestion.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Supplier;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Local raw response archive ({@code data/raw/{year}/{filename}}, gitignored) enabling
 * reproducible re-parsing and Golden Dataset extraction without hammering external endpoints.
 * Writes via a sibling temp file and atomic rename so interrupted downloads never poison the cache.
 */
@Component
public class RawSnapshotStore {

	private final Path baseDir;

	public RawSnapshotStore(@Value("${gomets.ingestion.raw-dir:data/raw}") String rawDir) {
		this.baseDir = Path.of(rawDir);
	}

	public record SnapshotResult(String content, boolean fetched) {
	}

	public String loadOrFetch(String subdir, String filename, boolean refresh, Supplier<String> fetcher) {
		return loadOrFetchWithSource(subdir, filename, refresh, fetcher).content();
	}

	public SnapshotResult loadOrFetchWithSource(String subdir, String filename, boolean refresh,
			Supplier<String> fetcher) {
		Path path = baseDir.resolve(subdir).resolve(filename);
		try {
			if (!refresh && Files.exists(path)) {
				return new SnapshotResult(Files.readString(path, StandardCharsets.UTF_8), false);
			}
			String content = fetcher.get();
			writeAtomically(path, content);
			return new SnapshotResult(content, true);
		} catch (IOException ex) {
			throw new IllegalStateException("Failed to access raw snapshot: " + path, ex);
		}
	}

	private static void writeAtomically(Path target, String content) throws IOException {
		Path parent = target.getParent();
		Files.createDirectories(parent);
		Path temp = Files.createTempFile(parent, target.getFileName().toString() + ".", ".tmp");
		try {
			Files.writeString(temp, content, StandardCharsets.UTF_8);
			try {
				Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
			} catch (AtomicMoveNotSupportedException ex) {
				Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException | RuntimeException ex) {
			Files.deleteIfExists(temp);
			throw ex;
		}
	}
}
