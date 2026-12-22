package com.gomets.ingestion;

import java.math.BigDecimal;
import java.util.List;

import com.gomets.player.PlayerModels.SavantOaaRecord;
import com.gomets.player.PlayerModels.SavantSprintSpeedRecord;
import com.gomets.player.PlayerModels.SeasonStatRecord;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class SeasonIngestionInvariantsTest {

	@Test
	void combinedRowWinsRegardlessOfOrderOrMissingTeam() {
		String json = """
				{
				  "stats": [{
				    "splits": [
				      {"player":{"id":1},"team":{"id":10},"numTeams":1,"stat":{"gamesPlayed":40,"hits":30}},
				      {"player":{"id":1},"team":{"id":20},"numTeams":2,"stat":{"gamesPlayed":90,"hits":80}},
				      {"player":{"id":2},"team":{"id":10},"numTeams":1,"stat":{"gamesPlayed":50,"hits":40}},
				      {"player":{"id":2},"stat":{"gamesPlayed":110,"hits":100}}
				    ]
				  }]
				}
				""";

		List<SeasonStatRecord> stats = SeasonIngestionParsers.parseSeasonStats(json, 2025, "hitting");

		assertThat(stats).hasSize(2);
		assertThat(stats.get(0).numTeams()).isEqualTo(2);
		assertThat(stats.get(0).gamesPlayed()).isEqualTo(90);
		assertThat(stats.get(1).teamId()).isNull();
		assertThat(stats.get(1).gamesPlayed()).isEqualTo(110);
	}

	@Test
	void parsesPitchingOutsDirectlyAndHandlesEmptyStatsPayload() {
		String pitching = """
				{"stats":[{"splits":[{"player":{"id":660271},"team":{"id":119},"stat":{"outs":141,"gamesStarted":14,"era":"2.87","whip":"1.04"}}]}]}
				""";
		List<SeasonStatRecord> rows = SeasonIngestionParsers.parseSeasonStats(pitching, 2025, "pitching");
		assertThat(rows).hasSize(1);
		assertThat(rows.getFirst().outsPitched()).isEqualTo(141);
		assertThat(rows.getFirst().era()).isEqualByComparingTo(new BigDecimal("2.87"));

		assertThat(SeasonIngestionParsers.parseSeasonStats("{}", 2025, "pitching")).isEmpty();
	}

	@Test
	void malformedNumericCellsBecomeNullOrSkipBadPlayerIdWithoutCrashing() {
		String oaaCsv = """
				"last_name, first_name",player_id,display_team_name,year,primary_pos_formatted,fielding_runs_prevented,outs_above_average,actual_success_rate_formatted,adj_estimated_success_rate_formatted
				"Bad, Id",not-a-num,Giants,2025,CF,1,1,80%,80%
				"Weird, Values",12345,Giants,2025,CF,NA,-,12.5%,bad%
				""";
		List<SavantOaaRecord> oaa = SeasonIngestionParsers.parseOaa(oaaCsv, 2025);
		assertThat(oaa).hasSize(1);
		assertThat(oaa.getFirst().playerId()).isEqualTo(12345L);
		assertThat(oaa.getFirst().fieldingRunsPrevented()).isNull();
		assertThat(oaa.getFirst().outsAboveAverage()).isNull();
		assertThat(oaa.getFirst().actualSuccessRate()).isNull();
		assertThat(oaa.getFirst().adjEstimatedSuccessRate()).isNull();
	}

	@Test
	void parsesSprintSpeedConvertingBlankAndNaToNull() {
		String csv = """
				"last_name, first_name",player_id,team_id,team,position,age,competitive_runs,bolts,hp_to_1b,sprint_speed
				"Lee, Jung Hoo",808982,137,SF,CF,26,280,,4.19,28.2
				"No, Team",22222,137,NA,DH,30,15,-,4.50,25.0
				""";
		List<SavantSprintSpeedRecord> rows = SeasonIngestionParsers.parseSprintSpeed(csv, 2025);
		assertThat(rows).hasSize(2);
		assertThat(rows.get(0).bolts()).isNull();
		assertThat(rows.get(0).sprintSpeed()).isEqualByComparingTo(new BigDecimal("28.2"));
		assertThat(rows.get(1).teamAbbr()).isNull();
		assertThat(rows.get(1).bolts()).isNull();
	}

	@Test
	void externalStatsClientCanBeTestedWithMockRestServiceServer() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		ExternalStatsClient client = new ExternalStatsClient(builder);

		server.expect(requestTo("https://statsapi.mlb.com/api/v1/teams?sportId=1"))
				.andExpect(header("User-Agent", "gomets-ingestion/1.0"))
				.andRespond(withSuccess("{\"teams\":[]}", MediaType.APPLICATION_JSON));

		String body = client.fetchMlbTeams();
		assertThat(body).isEqualTo("{\"teams\":[]}");
		server.verify();
	}
}
