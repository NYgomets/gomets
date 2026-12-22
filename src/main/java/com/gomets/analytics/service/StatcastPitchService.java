package com.gomets.analytics.service;

import java.time.LocalDate;
import java.util.List;

import com.gomets.analytics.persistence.StatcastPitchRepository;
import com.gomets.analytics.service.dto.StatcastPitchRecord;
import org.springframework.stereotype.Service;

@Service
public class StatcastPitchService {

	private final StatcastPitchRepository statcastPitchRepository;

	public StatcastPitchService(StatcastPitchRepository statcastPitchRepository) {
		this.statcastPitchRepository = statcastPitchRepository;
	}

	public int replaceDateRange(LocalDate startDate, LocalDate endDate, List<StatcastPitchRecord> pitches) {
		return statcastPitchRepository.replaceDateRange(startDate, endDate, pitches);
	}

	public long countByDateRange(LocalDate startDate, LocalDate endDate) {
		return statcastPitchRepository.countByDateRange(startDate, endDate);
	}
}
