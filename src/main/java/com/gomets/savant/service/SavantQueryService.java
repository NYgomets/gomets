package com.gomets.savant.service;

import java.util.List;

import com.gomets.player.service.PlayerQueryService;
import com.gomets.player.web.dto.PlayerSummaryResponse;
import com.gomets.savant.persistence.SavantMetricsRepository;
import com.gomets.savant.web.dto.PlayerSavantResponse;
import com.gomets.savant.web.dto.SavantProfileGroupResponse;
import com.gomets.savant.web.dto.SavantRawMetricsResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SavantQueryService {

	private final PlayerQueryService playerQueryService;
	private final SavantMetricsRepository savantMetricsRepository;

	public SavantQueryService(PlayerQueryService playerQueryService,
			SavantMetricsRepository savantMetricsRepository) {
		this.playerQueryService = playerQueryService;
		this.savantMetricsRepository = savantMetricsRepository;
	}

	public PlayerSavantResponse getSavantProfile(long playerId, int year) {
		PlayerSummaryResponse player = playerQueryService.getPlayerSummary(playerId);
		List<SavantProfileGroupResponse> groups = savantMetricsRepository.findPercentilesByPlayerAndYear(playerId, year)
				.stream()
				.map(r -> new SavantProfileGroupResponse(r.playerType(), SavantMetricCatalog.toLocalizedEntries(r)))
				.toList();
		SavantRawMetricsResponse rawMetrics = savantMetricsRepository.findJoinedRawMetrics(playerId, year)
				.orElse(null);
		return new PlayerSavantResponse(player, year, groups, rawMetrics);
	}
}
