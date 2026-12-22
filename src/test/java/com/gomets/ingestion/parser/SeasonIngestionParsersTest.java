package com.gomets.ingestion.parser;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.gomets.player.service.dto.MlbTeamRecord;
import com.gomets.player.service.dto.PlayerSourceRecord;
import com.gomets.savant.service.dto.SavantArmStrengthRecord;
import com.gomets.savant.service.dto.SavantOaaRecord;
import com.gomets.savant.service.dto.SavantPercentileRecord;
import com.gomets.player.service.dto.SeasonStatRecord;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import static org.assertj.core.api.Assertions.assertThat;

class SeasonIngestionParsersTest {

	@Test
	void resolvesMissingCurrentTeamNameUsingMlbTeamsMaster() throws IOException {
		List<MlbTeamRecord> teams = SeasonIngestionParsers.parseTeams(readGolden("mlb_teams.json"));
		Map<Integer, String> abbrById = teams.stream()
				.collect(Collectors.toMap(MlbTeamRecord::teamId, MlbTeamRecord::abbreviation));

		List<PlayerSourceRecord> players = SeasonIngestionParsers.parsePlayers(
				readGolden("players_2026_missing_team_name.json"), abbrById);

		assertThat(players).hasSize(2);
		assertThat(players.get(1).playerId()).isEqualTo(808982L);
		assertThat(players.get(1).currentTeamId()).isEqualTo(137);
		assertThat(players.get(1).currentTeam()).isEqualTo("SF");
	}

	@Test
	void prefersCombinedRowForTradedPlayer() throws IOException {
		List<SeasonStatRecord> stats = SeasonIngestionParsers.parseSeasonStats(
				readGolden("stats_hitting_2025.json"), 2025, "hitting");

		assertThat(stats).hasSize(2);
		SeasonStatRecord traded = stats.stream()
				.filter(s -> s.playerId() == 609280L)
				.findFirst()
				.orElseThrow();
		assertThat(traded.numTeams()).isEqualTo(2);
		assertThat(traded.gamesPlayed()).isEqualTo(94);
		assertThat(traded.hits()).isEqualTo(102);
		assertThat(traded.avg()).isEqualByComparingTo(new BigDecimal("0.318"));
	}

	@Test
	void parsesBatterPercentilesWithEmptyStringsAsNull() throws IOException {
		List<SavantPercentileRecord> rows = SeasonIngestionParsers.parsePercentiles(
				readGolden("pct_batter.csv"), 2025, "batter");

		assertThat(rows).hasSize(3);
		SavantPercentileRecord ohtani = rows.get(0);
		assertThat(ohtani.playerId()).isEqualTo(660271L);
		assertThat(ohtani.xwobaPct()).isEqualTo(99);
		assertThat(ohtani.armStrengthPct()).isNull();
		assertThat(ohtani.oaaPct()).isNull();
		assertThat(ohtani.batSpeedPct()).isEqualTo(93);

		SavantPercentileRecord lee = rows.get(1);
		assertThat(lee.squaredUpPct()).isEqualTo(95);
		assertThat(lee.oaaPct()).isEqualTo(11);

		SavantPercentileRecord legacy = rows.get(2);
		assertThat(legacy.batSpeedPct()).isNull();
		assertThat(legacy.squaredUpPct()).isNull();
		assertThat(legacy.swingLengthPct()).isNull();
	}

	@Test
	void parsesPitcherPercentilesForUnqualifiedTwoWayAndRegularStarter() throws IOException {
		List<SavantPercentileRecord> rows = SeasonIngestionParsers.parsePercentiles(
				readGolden("pct_pitcher.csv"), 2025, "pitcher");

		assertThat(rows).hasSize(2);
		SavantPercentileRecord ohtani = rows.get(0);
		assertThat(ohtani.playerId()).isEqualTo(660271L);
		assertThat(ohtani.maxEvPct()).isEqualTo(21);
		assertThat(ohtani.xeraPct()).isNull();
		assertThat(ohtani.fbVelocityPct()).isEqualTo(95);
		assertThat(ohtani.fbSpinPct()).isEqualTo(83);
		assertThat(ohtani.curveSpinPct()).isEqualTo(65);

		SavantPercentileRecord imanaga = rows.get(1);
		assertThat(imanaga.playerId()).isEqualTo(684007L);
		assertThat(imanaga.xeraPct()).isEqualTo(43);
		assertThat(imanaga.fbVelocityPct()).isEqualTo(8);
		assertThat(imanaga.curveSpinPct()).isNull();
	}

	@Test
	void preservesSeasonSpecificPositionChangesInOaa() throws IOException {
		SavantOaaRecord oaa2025 = SeasonIngestionParsers.parseOaa(readGolden("oaa_2025.csv"), 2025).getFirst();
		SavantOaaRecord oaa2026 = SeasonIngestionParsers.parseOaa(readGolden("oaa_2026.csv"), 2026).getFirst();

		assertThat(oaa2025.primaryPos()).isEqualTo("CF");
		assertThat(oaa2025.outsAboveAverage()).isEqualTo(-5);
		assertThat(oaa2025.actualSuccessRate()).isEqualTo(88);

		assertThat(oaa2026.primaryPos()).isEqualTo("RF");
		assertThat(oaa2026.outsAboveAverage()).isEqualTo(-6);
		assertThat(oaa2026.adjEstimatedSuccessRate()).isEqualTo(86);
	}

	@Test
	void keepsBothArmOverallAndMaxArmStrengthWhileIgnoringNaTeam() throws IOException {
		SavantArmStrengthRecord arm = SeasonIngestionParsers.parseArmStrength(
				readGolden("arm_strength_2025.csv"), 2025).getFirst();

		assertThat(arm.playerId()).isEqualTo(808982L);
		assertThat(arm.totalThrows()).isEqualTo(493);
		assertThat(arm.armOverall()).isEqualByComparingTo(new BigDecimal("91.4"));
		assertThat(arm.maxArmStrength()).isEqualByComparingTo(new BigDecimal("95.7"));
	}

	private static String readGolden(String name) throws IOException {
		ClassPathResource resource = new ClassPathResource("golden/" + name);
		try (InputStream is = resource.getInputStream()) {
			return new String(is.readAllBytes(), StandardCharsets.UTF_8);
		}
	}
}
