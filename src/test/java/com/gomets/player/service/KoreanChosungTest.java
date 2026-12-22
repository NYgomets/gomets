package com.gomets.player.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class KoreanChosungTest {

	@Test
	void koreanChosungExtractsAndDetectsInitialQueries() {
		assertThat(KoreanChosung.extract("이정후")).isEqualTo("ㅇㅈㅎ");
		assertThat(KoreanChosung.extract("오타니 쇼헤이")).isEqualTo("ㅇㅌㄴㅅㅎㅇ");
		assertThat(KoreanChosung.isChosungQuery("ㅇㅈㅎ")).isTrue();
		assertThat(KoreanChosung.isChosungQuery("이정후")).isFalse();
		assertThat(KoreanChosung.isChosungQuery("Ohtani")).isFalse();
	}
}
