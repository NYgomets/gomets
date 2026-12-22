package com.gomets.common;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CommonHelpersTest {

	@Test
	void csvParserHandlesBomQuotedCommasAndTrailingEmptyLines() {
		String csv = "\uFEFF\"last_name, first_name\",player_id,team\r\n\"Lee, Jung Hoo\",808982,SF\r\n\r\n";
		List<Map<String, String>> rows = CsvParser.parse(csv);

		assertThat(rows).hasSize(1);
		assertThat(rows.getFirst())
				.containsEntry("last_name, first_name", "Lee, Jung Hoo")
				.containsEntry("player_id", "808982")
				.containsEntry("team", "SF");
	}

	@Test
	void koreanChosungExtractsAndDetectsInitialQueries() {
		assertThat(KoreanChosung.extract("이정후")).isEqualTo("ㅇㅈㅎ");
		assertThat(KoreanChosung.extract("오타니 쇼헤이")).isEqualTo("ㅇㅌㄴㅅㅎㅇ");
		assertThat(KoreanChosung.isChosungQuery("ㅇㅈㅎ")).isTrue();
		assertThat(KoreanChosung.isChosungQuery("이정후")).isFalse();
		assertThat(KoreanChosung.isChosungQuery("Ohtani")).isFalse();
	}
}
