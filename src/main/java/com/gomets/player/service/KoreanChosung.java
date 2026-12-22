package com.gomets.player.service;

/**
 * Extracts Hangul initial consonants (초성) for lightweight autocomplete matching (e.g. {@code 이정후 -> ㅇㅈㅎ}).
 */
public final class KoreanChosung {

	private static final char HANGUL_BASE = 0xAC00;
	private static final char HANGUL_END = 0xD7A3;
	private static final int CHOSUNG_INTERVAL = 588;
	private static final char[] CHOSUNG = {
			'ㄱ', 'ㄲ', 'ㄴ', 'ㄷ', 'ㄸ', 'ㄹ', 'ㅁ', 'ㅂ', 'ㅃ',
			'ㅅ', 'ㅆ', 'ㅇ', 'ㅈ', 'ㅉ', 'ㅊ', 'ㅋ', 'ㅌ', 'ㅍ', 'ㅎ'
	};

	private KoreanChosung() {
	}

	public static String extract(String text) {
		if (text == null || text.isBlank()) {
			return null;
		}
		StringBuilder sb = new StringBuilder(text.length());
		for (int i = 0; i < text.length(); i++) {
			char ch = text.charAt(i);
			if (ch >= HANGUL_BASE && ch <= HANGUL_END) {
				int idx = (ch - HANGUL_BASE) / CHOSUNG_INTERVAL;
				sb.append(CHOSUNG[idx]);
			} else if (!Character.isWhitespace(ch)) {
				sb.append(ch);
			}
		}
		return sb.toString();
	}

	public static boolean isChosungQuery(String query) {
		if (query == null || query.isBlank()) {
			return false;
		}
		for (int i = 0; i < query.length(); i++) {
			char ch = query.charAt(i);
			if (Character.isWhitespace(ch)) {
				continue;
			}
			boolean isJamo = (ch >= 'ㄱ' && ch <= 'ㅎ');
			if (!isJamo) {
				return false;
			}
		}
		return true;
	}
}
