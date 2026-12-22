package com.gomets.player.persistence;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "players")
public class PlayerEntity {

	@Id
	@Column(name = "player_id", nullable = false)
	private Long playerId;

	@Column(name = "name_en", nullable = false, length = 120)
	private String nameEn;

	@Column(name = "name_ko", length = 120)
	private String nameKo;

	@Column(name = "name_chosung", length = 120)
	private String nameChosung;

	@Column(name = "primary_pos", length = 10)
	private String primaryPos;

	@Column(name = "bat_side", length = 1, columnDefinition = "CHAR(1)")
	private String batSide;

	@Column(name = "pitch_hand", length = 1, columnDefinition = "CHAR(1)")
	private String pitchHand;

	@Column(name = "current_team_id")
	private Integer currentTeamId;

	@Column(name = "current_team", length = 16)
	private String currentTeam;

	@Column(name = "active", nullable = false)
	private boolean active;

	@Column(name = "latest_season_year")
	private Short latestSeasonYear;

	@Column(name = "updated_at", insertable = false, updatable = false)
	private Instant updatedAt;

	protected PlayerEntity() {
	}

	public PlayerEntity(Long playerId, String nameEn, String nameKo, String nameChosung,
			String primaryPos, String batSide, String pitchHand,
			Integer currentTeamId, String currentTeam, boolean active, int seasonYear) {
		this.playerId = playerId;
		this.nameEn = nameEn;
		this.nameKo = nameKo;
		this.nameChosung = nameChosung;
		this.primaryPos = primaryPos;
		this.batSide = batSide;
		this.pitchHand = pitchHand;
		this.currentTeamId = currentTeamId;
		this.currentTeam = currentTeam;
		this.active = active;
		this.latestSeasonYear = (short) seasonYear;
	}

	/**
	 * Updates current-state fields only when {@code seasonYear} is equal to or newer than
	 * {@code latestSeasonYear}, preventing older-season backfills from overwriting newer team/pos.
	 */
	public void updateFromSource(String nameEn, String nameKo, String nameChosung,
			String primaryPos, String batSide, String pitchHand,
			Integer currentTeamId, String currentTeam, boolean active, int seasonYear) {
		if (nameKo != null) {
			this.nameKo = nameKo;
			this.nameChosung = nameChosung;
		}
		if (this.latestSeasonYear != null && seasonYear < this.latestSeasonYear) {
			return;
		}
		this.nameEn = nameEn;
		this.primaryPos = primaryPos;
		this.batSide = batSide;
		this.pitchHand = pitchHand;
		this.currentTeamId = currentTeamId;
		this.currentTeam = currentTeam;
		this.active = active;
		this.latestSeasonYear = (short) seasonYear;
	}

	public Long getPlayerId() {
		return playerId;
	}

	public String getNameEn() {
		return nameEn;
	}

	public String getNameKo() {
		return nameKo;
	}

	public String getNameChosung() {
		return nameChosung;
	}

	public String getPrimaryPos() {
		return primaryPos;
	}

	public String getBatSide() {
		return batSide;
	}

	public String getPitchHand() {
		return pitchHand;
	}

	public Integer getCurrentTeamId() {
		return currentTeamId;
	}

	public String getCurrentTeam() {
		return currentTeam;
	}

	public boolean isActive() {
		return active;
	}

	public Short getLatestSeasonYear() {
		return latestSeasonYear;
	}
}
