package com.gomets.common.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Minimal RFC-4180 CSV parser supporting UTF-8 BOM, quoted commas (e.g. {@code "Lee, Jung Hoo"}),
 * escaped quotes ({@code ""}), and CRLF/LF newlines without external dependencies.
 */
public final class CsvParser {

	private CsvParser() {
	}

	public static List<Map<String, String>> parse(String rawCsv) {
		if (rawCsv == null || rawCsv.isBlank()) {
			return List.of();
		}
		String csv = rawCsv.charAt(0) == '\uFEFF' ? rawCsv.substring(1) : rawCsv;
		List<List<String>> rows = parseRows(csv);
		if (rows.isEmpty()) {
			return List.of();
		}
		List<String> headers = rows.getFirst();
		List<Map<String, String>> result = new ArrayList<>(Math.max(0, rows.size() - 1));
		for (int i = 1; i < rows.size(); i++) {
			List<String> values = rows.get(i);
			if (values.size() == 1 && values.getFirst().isEmpty()) {
				continue;
			}
			Map<String, String> row = new LinkedHashMap<>(headers.size());
			for (int c = 0; c < headers.size(); c++) {
				String key = headers.get(c).trim();
				String val = c < values.size() ? values.get(c).trim() : "";
				row.put(key, val);
			}
			result.add(row);
		}
		return result;
	}

	private static List<List<String>> parseRows(String csv) {
		List<List<String>> rows = new ArrayList<>();
		List<String> currentRow = new ArrayList<>();
		StringBuilder field = new StringBuilder();
		boolean inQuotes = false;

		for (int i = 0; i < csv.length(); i++) {
			char ch = csv.charAt(i);
			if (inQuotes) {
				if (ch == '"') {
					if (i + 1 < csv.length() && csv.charAt(i + 1) == '"') {
						field.append('"');
						i++;
					} else {
						inQuotes = false;
					}
				} else {
					field.append(ch);
				}
			} else {
				if (ch == '"') {
					inQuotes = true;
				} else if (ch == ',') {
					currentRow.add(field.toString());
					field.setLength(0);
				} else if (ch == '\r') {
					currentRow.add(field.toString());
					field.setLength(0);
					rows.add(currentRow);
					currentRow = new ArrayList<>();
					if (i + 1 < csv.length() && csv.charAt(i + 1) == '\n') {
						i++;
					}
				} else if (ch == '\n') {
					currentRow.add(field.toString());
					field.setLength(0);
					rows.add(currentRow);
					currentRow = new ArrayList<>();
				} else {
					field.append(ch);
				}
			}
		}

		if (field.length() > 0 || !currentRow.isEmpty()) {
			currentRow.add(field.toString());
			rows.add(currentRow);
		}
		return rows;
	}
}
