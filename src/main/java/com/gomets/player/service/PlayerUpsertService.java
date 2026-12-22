package com.gomets.player.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.gomets.player.persistence.KoreanNameSeedLoader;
import com.gomets.player.persistence.MlbTeamRepository;
import com.gomets.player.persistence.PlayerEntity;
import com.gomets.player.persistence.PlayerJpaRepository;
import com.gomets.player.persistence.PlayerSeasonStatsRepository;
import com.gomets.player.service.dto.MlbTeamRecord;
import com.gomets.player.service.dto.PlayerSourceRecord;
import com.gomets.player.service.dto.SeasonStatRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlayerUpsertService {

	private final PlayerJpaRepository playerJpaRepository;
	private final KoreanNameSeedLoader koreanNameSeedLoader;
	private final MlbTeamRepository teamRepository;
	private final PlayerSeasonStatsRepository seasonStatsRepository;

	public PlayerUpsertService(PlayerJpaRepository playerJpaRepository,
			KoreanNameSeedLoader koreanNameSeedLoader,
			MlbTeamRepository teamRepository,
			PlayerSeasonStatsRepository seasonStatsRepository) {
		this.playerJpaRepository = playerJpaRepository;
		this.koreanNameSeedLoader = koreanNameSeedLoader;
		this.teamRepository = teamRepository;
		this.seasonStatsRepository = seasonStatsRepository;
	}

	public int upsertTeams(List<MlbTeamRecord> teams) {
		return teamRepository.batchUpsert(teams);
	}

	@Transactional(readOnly = true)
	public Map<Integer, String> findTeamAbbreviationMap() {
		return teamRepository.findAbbreviationMap();
	}

	public int upsertSeasonStats(List<SeasonStatRecord> stats) {
		return seasonStatsRepository.batchUpsert(stats);
	}

	@Transactional
	public int upsertPlayers(List<PlayerSourceRecord> sources, int seasonYear) {
		if (sources.isEmpty()) {
			return 0;
		}
		List<Long> ids = sources.stream().map(PlayerSourceRecord::playerId).toList();
		Map<Long, PlayerEntity> existing = playerJpaRepository.findAllById(ids).stream()
				.collect(Collectors.toMap(PlayerEntity::getPlayerId, Function.identity()));

		List<PlayerEntity> toSave = new ArrayList<>(sources.size());
		for (PlayerSourceRecord src : sources) {
			String nameKo = koreanNameSeedLoader.findKoreanName(src.playerId());
			String chosung = nameKo != null ? KoreanChosung.extract(nameKo) : null;
			PlayerEntity entity = existing.get(src.playerId());
			if (entity == null) {
				toSave.add(new PlayerEntity(
						src.playerId(), src.nameEn(), nameKo, chosung,
						src.primaryPos(), src.batSide(), src.pitchHand(),
						src.currentTeamId(), src.currentTeam(), src.active(), seasonYear));
			} else {
				entity.updateFromSource(
						src.nameEn(), nameKo, chosung,
						src.primaryPos(), src.batSide(), src.pitchHand(),
						src.currentTeamId(), src.currentTeam(), src.active(), seasonYear);
				toSave.add(entity);
			}
		}
		playerJpaRepository.saveAll(toSave);
		return toSave.size();
	}
}
