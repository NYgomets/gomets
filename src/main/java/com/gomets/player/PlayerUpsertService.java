package com.gomets.player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.gomets.common.KoreanChosung;
import com.gomets.player.PlayerModels.PlayerSourceRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlayerUpsertService {

	private final PlayerJpaRepository playerJpaRepository;
	private final KoreanNameSeedLoader koreanNameSeedLoader;

	public PlayerUpsertService(PlayerJpaRepository playerJpaRepository,
			KoreanNameSeedLoader koreanNameSeedLoader) {
		this.playerJpaRepository = playerJpaRepository;
		this.koreanNameSeedLoader = koreanNameSeedLoader;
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
