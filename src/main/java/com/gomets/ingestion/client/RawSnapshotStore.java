package com.gomets.ingestion.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Local raw response archive ({@code data/raw/{year}/{filename}}, gitignored) enabling
 * reproducible re-parsing and Golden Dataset extraction without hammering external endpoints.
 */
@Component
public class RawSnapshotStore {

	private final Path baseDir;

	public RawSnapshotStore(@Value("${gomets.ingestion.raw-dir:data/raw}") String rawDir) {
		this.baseDir = Path.of(rawDir);
	}

	public String loadOrFetch(String subdir, String filename, boolean refresh, Supplier<String> fetcher) {
		Path path = baseDir.resolve(subdir).resolve(filename);
		try {
			if (!refresh && Files.exists(path)) {
				return Files.readString(path, StandardCharsets.UTF_8);
			}
			String content = fetcher.get();
			Files.createDirectories(path.getParent());
			Files.writeString(path, content, StandardCharsets.UTF_8);
			return content;
		} catch (IOException ex) {
			throw new IllegalStateException("Failed to access raw snapshot: " + path, ex);
		}
	}
}
