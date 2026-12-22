package com.gomets.ingestion.client;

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
}
