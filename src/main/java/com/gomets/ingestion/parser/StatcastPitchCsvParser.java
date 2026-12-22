package com.gomets.ingestion.parser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.gomets.analytics.service.dto.StatcastPitchRecord;

/**
 * Streaming header-indexed parser for Baseball Savant {@code statcast_search/csv} payloads.
 * Extracts only the 37 columns stored in {@code statcast_pitches} without materializing
 * 119-entry per-row maps, preserving {@code pitch_type=NULL} automated calls and pre-2023
 * {@code bat_speed}/{@code swing_length} NULLs while rounding decimals deterministically.
 */
public final class StatcastPitchCsvParser {

	private static final String[] REQUIRED_HEADERS = {
			"game_date", "game_pk", "at_bat_number", "pitch_number", "game_year", "game_type",
			"batter", "pitcher", "stand", "p_throws", "pitch_type", "pitch_name",
			"release_speed", "release_spin_rate", "balls", "strikes", "outs_when_up", "inning",
			"zone", "type", "description", "events", "bb_type",
			"launch_speed", "launch_angle", "hit_distance_sc", "launch_speed_angle",
			"estimated_ba_using_speedangle", "estimated_slg_using_speedangle", "estimated_woba_using_speedangle",
			"woba_value", "woba_denom", "babip_value", "iso_value", "delta_run_exp",
			"bat_speed", "swing_length"
	};

	private StatcastPitchCsvParser() {
	}

	public record ParseResult(List<StatcastPitchRecord> pitches, int skippedRows) {
	}

	public static ParseResult parse(String csv) {
		if (csv == null || csv.isBlank()) {
			return new ParseResult(List.of(), 0);
		}
		try (Reader reader = new StringReader(csv)) {
			return parse(reader);
		} catch (IOException ex) {
			throw new IllegalStateException("Failed to read Statcast CSV string", ex);
		}
	}

	public static ParseResult parse(Reader rawReader) throws IOException {
		Reader reader = rawReader.markSupported() ? rawReader : new BufferedReader(rawReader);
		List<String> headers = readRecord(reader, true);
		if (headers == null || headers.isEmpty()) {
			return new ParseResult(List.of(), 0);
		}

		Map<String, Integer> headerIndex = new HashMap<>(headers.size() * 2);
		for (int i = 0; i < headers.size(); i++) {
			headerIndex.putIfAbsent(headers.get(i).trim(), i);
		}

		int[] idx = new int[REQUIRED_HEADERS.length];
		for (int i = 0; i < REQUIRED_HEADERS.length; i++) {
			Integer colIdx = headerIndex.get(REQUIRED_HEADERS[i]);
			if (colIdx == null) {
				throw new IllegalArgumentException("Missing required Statcast CSV column: " + REQUIRED_HEADERS[i]);
			}
			idx[i] = colIdx;
		}

		List<StatcastPitchRecord> pitches = new ArrayList<>();
		int skipped = 0;
		List<String> row;
		while ((row = readRecord(reader, false)) != null) {
			if (row.size() == 1 && row.getFirst().isEmpty()) {
				continue;
			}
			StatcastPitchRecord record = toRecord(row, idx);
			if (record == null) {
				skipped++;
			} else {
				pitches.add(record);
			}
		}
		return new ParseResult(pitches, skipped);
	}

	private static StatcastPitchRecord toRecord(List<String> row, int[] idx) {
		LocalDate gameDate = dateOrNull(cell(row, idx[0]));
		Integer gamePk = intOrNull(cell(row, idx[1]));
		Short atBatNumber = shortOrNull(cell(row, idx[2]));
		Byte pitchNumber = byteOrNull(cell(row, idx[3]));
		Short gameYear = shortOrNull(cell(row, idx[4]));
		String gameType = singleCharOrNull(cell(row, idx[5]));
		Long batterId = longOrNull(cell(row, idx[6]));
		Long pitcherId = longOrNull(cell(row, idx[7]));

		if (gameDate == null || gamePk == null || atBatNumber == null || pitchNumber == null
				|| gameYear == null || gameType == null || batterId == null || pitcherId == null) {
			return null;
		}

		return new StatcastPitchRecord(
				gameDate,
				gamePk,
				atBatNumber,
				pitchNumber,
				gameYear,
				gameType,
				batterId,
				pitcherId,
				singleCharOrNull(cell(row, idx[8])),
				singleCharOrNull(cell(row, idx[9])),
				truncateOrNull(cell(row, idx[10]), 8),
				truncateOrNull(cell(row, idx[11]), 40),
				decimalOrNull(cell(row, idx[12]), 2),
				shortOrNull(cell(row, idx[13])),
				byteOrNull(cell(row, idx[14])),
				byteOrNull(cell(row, idx[15])),
				byteOrNull(cell(row, idx[16])),
				byteOrNull(cell(row, idx[17])),
				byteOrNull(cell(row, idx[18])),
				singleCharOrNull(cell(row, idx[19])),
				truncateOrNull(cell(row, idx[20]), 40),
				truncateOrNull(cell(row, idx[21]), 40),
				truncateOrNull(cell(row, idx[22]), 20),
				decimalOrNull(cell(row, idx[23]), 2),
				decimalOrNull(cell(row, idx[24]), 2),
				shortOrNull(cell(row, idx[25])),
				byteOrNull(cell(row, idx[26])),
				decimalOrNull(cell(row, idx[27]), 4),
				decimalOrNull(cell(row, idx[28]), 4),
				decimalOrNull(cell(row, idx[29]), 4),
				decimalOrNull(cell(row, idx[30]), 3),
				byteOrNull(cell(row, idx[31])),
				byteOrNull(cell(row, idx[32])),
				byteOrNull(cell(row, idx[33])),
				decimalOrNull(cell(row, idx[34]), 4),
				decimalOrNull(cell(row, idx[35]), 2),
				decimalOrNull(cell(row, idx[36]), 2)
		);
	}

	private static String cell(List<String> row, int colIdx) {
		return colIdx < row.size() ? row.get(colIdx) : null;
	}

	private static String blankToNull(String raw) {
		if (raw == null) {
			return null;
		}
		String trimmed = raw.trim();
		if (trimmed.isEmpty() || "NA".equalsIgnoreCase(trimmed) || "null".equalsIgnoreCase(trimmed)) {
			return null;
		}
		return trimmed;
	}

	private static String singleCharOrNull(String raw) {
		String clean = blankToNull(raw);
		return clean != null && clean.length() == 1 ? clean : null;
	}

	private static String truncateOrNull(String raw, int maxLen) {
		String clean = blankToNull(raw);
		if (clean == null) {
			return null;
		}
		return clean.length() > maxLen ? clean.substring(0, maxLen) : clean;
	}

	private static LocalDate dateOrNull(String raw) {
		String clean = blankToNull(raw);
		if (clean == null) {
			return null;
		}
		try {
			return LocalDate.parse(clean);
		} catch (DateTimeParseException ex) {
			return null;
		}
	}

	private static Long longOrNull(String raw) {
		String clean = blankToNull(raw);
		if (clean == null) {
			return null;
		}
		try {
			return Long.parseLong(clean);
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	private static Integer intOrNull(String raw) {
		String clean = blankToNull(raw);
		if (clean == null) {
			return null;
		}
		try {
			return Integer.parseInt(clean);
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	private static Short shortOrNull(String raw) {
		String clean = blankToNull(raw);
		if (clean == null) {
			return null;
		}
		try {
			return Short.parseShort(clean);
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	private static Byte byteOrNull(String raw) {
		String clean = blankToNull(raw);
		if (clean == null) {
			return null;
		}
		try {
			return Byte.parseByte(clean);
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	private static BigDecimal decimalOrNull(String raw, int scale) {
		String clean = blankToNull(raw);
		if (clean == null) {
			return null;
		}
		try {
			return new BigDecimal(clean).setScale(scale, RoundingMode.HALF_UP);
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	/**
	 * Reads one RFC-4180 CSV record from {@code reader}, handling quotes, escaped {@code ""},
	 * commas and newlines inside quoted fields, CRLF/LF line endings, and optional UTF-8 BOM.
	 */
	private static List<String> readRecord(Reader reader, boolean stripBom) throws IOException {
		List<String> fields = new ArrayList<>();
		StringBuilder field = new StringBuilder();
		boolean inQuotes = false;
		boolean started = false;
		boolean firstChar = stripBom;

		int c;
		while ((c = reader.read()) != -1) {
			if (firstChar) {
				firstChar = false;
				if (c == '\uFEFF') {
					continue;
				}
			}
			started = true;
			if (inQuotes) {
				if (c == '"') {
					reader.mark(1);
					int next = reader.read();
					if (next == '"') {
						field.append('"');
					} else {
						inQuotes = false;
						if (next != -1) {
							if (next == ',') {
								fields.add(field.toString());
								field.setLength(0);
							} else if (next == '\n') {
								fields.add(field.toString());
								return fields;
							} else if (next == '\r') {
								consumeOptionalLf(reader);
								fields.add(field.toString());
								return fields;
							} else {
								field.append((char) next);
							}
						}
					}
				} else {
					field.append((char) c);
				}
			} else if (c == '"' && field.isEmpty()) {
				inQuotes = true;
			} else if (c == ',') {
				fields.add(field.toString());
				field.setLength(0);
			} else if (c == '\n') {
				fields.add(field.toString());
				return fields;
			} else if (c == '\r') {
				consumeOptionalLf(reader);
				fields.add(field.toString());
				return fields;
			} else {
				field.append((char) c);
			}
		}

		if (!started) {
			return null;
		}
		fields.add(field.toString());
		return fields;
	}

	private static void consumeOptionalLf(Reader reader) throws IOException {
		reader.mark(1);
		int next = reader.read();
		if (next != '\n' && next != -1) {
			reader.reset();
		}
	}
}
