package com.gomets.player;

import java.util.List;

import com.gomets.common.KoreanChosung;
import com.gomets.common.NotFoundException;
import com.gomets.player.PlayerModels.PlayerSavantResponse;
import com.gomets.player.PlayerModels.PlayerSeasonStatResponse;
import com.gomets.player.PlayerModels.PlayerStatsResponse;
import com.gomets.player.PlayerModels.PlayerSummaryResponse;
import com.gomets.player.PlayerModels.SavantProfileGroupResponse;
import com.gomets.player.PlayerModels.SavantRawMetricsResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PlayerQueryService {

	private final PlayerJpaRepository playerJpaRepository;
	private final SavantMetricsRepository savantMetricsRepository;
	private final PlayerSeasonStatsRepository seasonStatsRepository;

	public PlayerQueryService(PlayerJpaRepository playerJpaRepository,
			SavantMetricsRepository savantMetricsRepository,
			PlayerSeasonStatsRepository seasonStatsRepository) {
		this.playerJpaRepository = playerJpaRepository;
		this.savantMetricsRepository = savantMetricsRepository;
		this.seasonStatsRepository = seasonStatsRepository;
	}

	public List<PlayerSummaryResponse> searchPlayers(String query, int limit) {
		String trimmed = query == null ? "" : query.trim();
		if (trimmed.isEmpty()) {
			throw new IllegalArgumentException("검색어(q)를 입력해 주세요.");
		}
		int boundedLimit = Math.min(Math.max(limit, 1), 50);
		PageRequest page = PageRequest.of(0, boundedLimit);

		List<PlayerEntity> found;
		if (KoreanChosung.isChosungQuery(trimmed)) {
			found = playerJpaRepository.searchByChosungPrefix(trimmed.replaceAll("\\s+", ""), page);
		} else if (containsHangul(trimmed)) {
			found = playerJpaRepository.searchByNameKoPrefix(trimmed, page);
		} else {
			found = playerJpaRepository.searchByNameEnWordPrefix(trimmed, page);
		}
		return found.stream().map(PlayerQueryService::toSummary).toList();
	}

	public PlayerSavantResponse getSavantProfile(long playerId, int year) {
		PlayerEntity entity = findPlayerOrThrow(playerId);
		List<SavantProfileGroupResponse> groups = savantMetricsRepository.findPercentilesByPlayerAndYear(playerId, year)
				.stream()
				.map(r -> new SavantProfileGroupResponse(r.playerType(), SavantMetricCatalog.toLocalizedEntries(r)))
				.toList();
		SavantRawMetricsResponse rawMetrics = savantMetricsRepository.findJoinedRawMetrics(playerId, year)
				.orElse(null);
		return new PlayerSavantResponse(toSummary(entity), year, groups, rawMetrics);
	}

	public PlayerStatsResponse getSeasonStats(long playerId, int year) {
		PlayerEntity entity = findPlayerOrThrow(playerId);
		List<PlayerSeasonStatResponse> stats = seasonStatsRepository.findByPlayerAndYear(playerId, year);
		return new PlayerStatsResponse(toSummary(entity), year, stats);
	}

	private PlayerEntity findPlayerOrThrow(long playerId) {
		return playerJpaRepository.findById(playerId)
				.orElseThrow(() -> new NotFoundException("선수를 찾을 수 없습니다: playerId=" + playerId));
	}

	private static PlayerSummaryResponse toSummary(PlayerEntity p) {
		return new PlayerSummaryResponse(
				p.getPlayerId(),
				p.getNameEn(),
				p.getNameKo(),
				p.getPrimaryPos(),
				p.getBatSide(),
				p.getPitchHand(),
				p.getCurrentTeamId(),
				p.getCurrentTeam(),
				p.isActive()
		);
	}

	private static boolean containsHangul(String text) {
		for (int i = 0; i < text.length(); i++) {
			char ch = text.charAt(i);
			if (ch >= 0xAC00 && ch <= 0xD7A3) {
				return true;
			}
		}
		return false;
	}
}
