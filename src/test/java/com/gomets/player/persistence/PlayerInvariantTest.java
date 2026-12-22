package com.gomets.player.persistence;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PlayerInvariantTest {

	@Test
	void olderSeasonDoesNotOverwriteNewerTeamOrPosition() {
		PlayerEntity player = new PlayerEntity(
				684007L, "Shota Imanaga", "이마나가 쇼타", "ㅇㅁㄴㄱㅅㅌ",
				"P", "L", "L", 140, "TEX", true, 2026);

		player.updateFromSource(
				"Shota Imanaga", null, null,
				"SP", "L", "L", 112, "CHC", true, 2025);

		assertThat(player.getCurrentTeam()).isEqualTo("TEX");
		assertThat(player.getCurrentTeamId()).isEqualTo(140);
		assertThat(player.getPrimaryPos()).isEqualTo("P");
		assertThat(player.getLatestSeasonYear()).isEqualTo((short) 2026);
		assertThat(player.getNameKo()).isEqualTo("이마나가 쇼타");
	}

	@Test
	void newerOrSameSeasonUpdatesCurrentProfile() {
		PlayerEntity player = new PlayerEntity(
				684007L, "Shota Imanaga", null, null,
				"P", "L", "L", 112, "CHC", true, 2025);

		player.updateFromSource(
				"Shota Imanaga", "이마나가 쇼타", "ㅇㅁㄴㄱㅅㅌ",
				"P", "L", "L", 140, "TEX", true, 2026);

		assertThat(player.getCurrentTeam()).isEqualTo("TEX");
		assertThat(player.getLatestSeasonYear()).isEqualTo((short) 2026);
		assertThat(player.getNameKo()).isEqualTo("이마나가 쇼타");
	}

	@Test
	void existingRowWithoutLatestSeasonYearAcceptsIncomingUpdate() {
		PlayerEntity player = new PlayerEntity(
				100L, "Test Player", null, null,
				"OF", "R", "R", 101, "AAA", true, 2025);
		// Simulate same-season re-run updating team after mid-season trade
		player.updateFromSource(
				"Test Player", null, null,
				"OF", "R", "R", 102, "BBB", true, 2025);

		assertThat(player.getCurrentTeam()).isEqualTo("BBB");
		assertThat(player.getCurrentTeamId()).isEqualTo(102);
	}
}
