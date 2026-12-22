package com.gomets.ingestion.client;

import java.net.http.HttpClient;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ExternalStatsClient {

	private final RestClient restClient;

	@Autowired
	public ExternalStatsClient() {
		this(RestClient.builder().requestFactory(defaultRequestFactory()));
	}

	/** Package-private constructor for {@code MockRestServiceServer} / unit testing. */
	ExternalStatsClient(RestClient.Builder builder) {
		this.restClient = builder
				.defaultHeader("User-Agent", "gomets-ingestion/1.0")
				.build();
	}

	private static JdkClientHttpRequestFactory defaultRequestFactory() {
		HttpClient httpClient = HttpClient.newBuilder()
				.connectTimeout(Duration.ofSeconds(10))
				.build();
		JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
		factory.setReadTimeout(Duration.ofSeconds(30));
		return factory;
	}

	public String fetchMlbTeams() {
		return get("https://statsapi.mlb.com/api/v1/teams?sportId=1");
	}

	public String fetchMlbPlayers(int season) {
		return get("https://statsapi.mlb.com/api/v1/sports/1/players?season=" + season);
	}

	public String fetchMlbSeasonStats(int season, String statGroup) {
		return get("https://statsapi.mlb.com/api/v1/stats?stats=season&group=" + statGroup
				+ "&season=" + season + "&playerPool=ALL&limit=2500");
	}

	public String fetchSavantPercentiles(int season, String playerType) {
		return get("https://baseballsavant.mlb.com/leaderboard/percentile-rankings?type=" + playerType
				+ "&year=" + season + "&position=&team=&csv=true");
	}

	public String fetchSavantSprintSpeed(int season) {
		return get("https://baseballsavant.mlb.com/leaderboard/sprint_speed?min_opp=10&year=" + season
				+ "&position=&team=&csv=true");
	}

	public String fetchSavantOaa(int season) {
		return get("https://baseballsavant.mlb.com/leaderboard/outs_above_average?type=Fielder&startYear="
				+ season + "&endYear=" + season
				+ "&split=yes&team=&range=year&min=q&pos=&roles=&viz=hide&csv=true");
	}

	public String fetchSavantArmStrength(int season) {
		return get("https://baseballsavant.mlb.com/leaderboard/arm-strength?type=player&year=" + season
				+ "&minThrows=50&pos=&team=&csv=true");
	}

	private String get(String url) {
		String body = restClient.get()
				.uri(url)
				.retrieve()
				.body(String.class);
		return body == null ? "" : body;
	}
}
