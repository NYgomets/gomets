package com.gomets.savant.service;

import java.util.ArrayList;
import java.util.List;

import com.gomets.savant.web.dto.SavantMetricEntry;
import com.gomets.savant.service.dto.SavantPercentileRecord;

/**
 * Korean labels and concise interpretations for official Baseball Savant 1-100 percentile metrics.
 */
public final class SavantMetricCatalog {

	private SavantMetricCatalog() {
	}

	public static List<SavantMetricEntry> toLocalizedEntries(SavantPercentileRecord r) {
		List<SavantMetricEntry> entries = new ArrayList<>();
		add(entries, "xwoba", "xwOBA", "타구 속도·발사각·볼넷·삼진 기반 기대 가중출루율", r.xwobaPct());
		add(entries, "xba", "xBA", "타구 질과 삼진으로 추정한 기대 타율", r.xbaPct());
		add(entries, "xslg", "xSLG", "타구 질 기반 기대 장타율", r.xslgPct());
		add(entries, "xiso", "xISO", "기대 순장타율 (xSLG - xBA)", r.xisoPct());
		add(entries, "xobp", "xOBP", "기대 출루율", r.xobpPct());
		add(entries, "brl", "Barrel", "홈런·장타 확률이 가장 높은 배럴 타구 총 개수", r.brlPct());
		add(entries, "brl_percent", "Barrel %", "인플레이 타구 중 배럴 타구 비율", r.brlPercentPct());
		add(entries, "exit_velocity", "평균 타구속도", "인플레이 타구의 평균 속도 (mph)", r.exitVelocityPct());
		add(entries, "max_ev", "최고 타구속도", "시즌 최고 타구 속도 (mph)", r.maxEvPct());
		add(entries, "hard_hit_percent", "Hard-Hit %", "95mph 이상 강한 타구 비율", r.hardHitPct());
		add(entries, "k_percent", "K %", "삼진 비율 (타자는 낮을수록, 투수는 높을수록 상위 백분위)", r.kPct());
		add(entries, "bb_percent", "BB %", "볼넷 비율 (타자는 높을수록, 투수는 낮을수록 상위 백분위)", r.bbPct());
		add(entries, "whiff_percent", "Whiff %", "스윙 대비 헛스윙 비율", r.whiffPct());
		add(entries, "chase_percent", "Chase %", "스트라이크 존 바깥 공에 스윙한 비율", r.chasePct());
		add(entries, "arm_strength", "송구 강도", "야수 상위 송구 속도 백분위", r.armStrengthPct());

		if ("batter".equals(r.playerType())) {
			add(entries, "sprint_speed", "주력 (Sprint Speed)", "최고 속도 구간 주루 스피드 (ft/s)", r.sprintSpeedPct());
			add(entries, "oaa", "수비 범위 (OAA)", "평균 대비 추가 처리한 아웃 카운트", r.oaaPct());
			add(entries, "bat_speed", "배트 스피드", "스윙 시 배트 헤드 속도 (2023 하반기~)", r.batSpeedPct());
			add(entries, "squared_up_rate", "정타 비율", "배트·공 속도 대비 이상적 에너지 전달 스윙 비율 (2023 하반기~)", r.squaredUpPct());
			add(entries, "swing_length", "스윙 길이", "스윙 궤적 길이 (짧을수록 콘택트 유리, 2023 하반기~)", r.swingLengthPct());
		} else {
			add(entries, "xera", "xERA", "허용 xwOBA를 평균자책점 척도로 환산한 기대 ERA", r.xeraPct());
			add(entries, "fb_velocity", "패스트볼 구속", "직구류 평균 구속 백분위", r.fbVelocityPct());
			add(entries, "fb_spin", "패스트볼 회전수", "직구류 평균 회전수(rpm) 백분위", r.fbSpinPct());
			add(entries, "curve_spin", "커브 회전수", "커브 평균 회전수(rpm) 백분위", r.curveSpinPct());
		}
		return entries;
	}

	private static void add(List<SavantMetricEntry> target, String code, String labelKo, String descKo, Integer pct) {
		if (pct != null) {
			target.add(new SavantMetricEntry(code, labelKo, descKo, pct));
		}
	}
}
