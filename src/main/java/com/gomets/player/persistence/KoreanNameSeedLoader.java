package com.gomets.player.persistence;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.gomets.common.util.CsvParser;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class KoreanNameSeedLoader {

	private final Map<Long, String> koreanNames;

	public KoreanNameSeedLoader() {
		this.koreanNames = loadSeed();
	}

	public String findKoreanName(long playerId) {
		return koreanNames.get(playerId);
	}

	private static Map<Long, String> loadSeed() {
		ClassPathResource resource = new ClassPathResource("seed/player_names_ko.csv");
		if (!resource.exists()) {
			return Map.of();
		}
		try (InputStream is = resource.getInputStream()) {
			String csv = new String(is.readAllBytes(), StandardCharsets.UTF_8);
			List<Map<String, String>> rows = CsvParser.parse(csv);
			Map<Long, String> map = new HashMap<>(rows.size());
			for (Map<String, String> row : rows) {
				String idStr = row.get("player_id");
				String nameKo = row.get("name_ko");
				if (idStr != null && !idStr.isBlank() && nameKo != null && !nameKo.isBlank()) {
					map.put(Long.parseLong(idStr), nameKo);
				}
			}
			return Map.copyOf(map);
		} catch (IOException ex) {
			throw new IllegalStateException("Failed to read seed/player_names_ko.csv", ex);
		}
	}
}
