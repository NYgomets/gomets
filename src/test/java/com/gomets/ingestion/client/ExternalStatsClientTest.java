package com.gomets.ingestion.client;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ExternalStatsClientTest {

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

	@Test
	void fetchStatcastPitchesBuildsRegularSeasonDateWindowUrl() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		ExternalStatsClient client = new ExternalStatsClient(builder);

		String expected = "https://baseballsavant.mlb.com/statcast_search/csv"
				+ "?all=true&hfGT=R%7C&hfSea=2025%7C&player_type=pitcher"
				+ "&game_date_gt=2025-07-04&game_date_lt=2025-07-06&type=details";
		server.expect(requestTo(expected))
				.andExpect(header("User-Agent", "gomets-ingestion/1.0"))
				.andRespond(withSuccess("game_date,game_pk\n", MediaType.TEXT_PLAIN));

		String body = client.fetchStatcastPitches(LocalDate.of(2025, 7, 4), LocalDate.of(2025, 7, 6));
		assertThat(body).isEqualTo("game_date,game_pk\n");
		server.verify();
	}
}
