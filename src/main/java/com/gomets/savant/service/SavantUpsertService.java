package com.gomets.savant.service;

import java.util.List;

import com.gomets.savant.persistence.SavantMetricsRepository;
import com.gomets.savant.service.dto.SavantArmStrengthRecord;
import com.gomets.savant.service.dto.SavantOaaRecord;
import com.gomets.savant.service.dto.SavantPercentileRecord;
import com.gomets.savant.service.dto.SavantSprintSpeedRecord;
import org.springframework.stereotype.Service;

@Service
public class SavantUpsertService {

	private final SavantMetricsRepository savantMetricsRepository;

	public SavantUpsertService(SavantMetricsRepository savantMetricsRepository) {
		this.savantMetricsRepository = savantMetricsRepository;
	}

	public int upsertPercentiles(List<SavantPercentileRecord> rows) {
		return savantMetricsRepository.batchUpsertPercentiles(rows);
	}

	public int upsertSprintSpeed(List<SavantSprintSpeedRecord> rows) {
		return savantMetricsRepository.batchUpsertSprintSpeed(rows);
	}

	public int upsertOaa(List<SavantOaaRecord> rows) {
		return savantMetricsRepository.batchUpsertOaa(rows);
	}

	public int upsertArmStrength(List<SavantArmStrengthRecord> rows) {
		return savantMetricsRepository.batchUpsertArmStrength(rows);
	}
}
