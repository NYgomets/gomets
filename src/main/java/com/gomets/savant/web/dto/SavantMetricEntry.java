package com.gomets.savant.web.dto;

public record SavantMetricEntry(
		String code,
		String labelKo,
		String descriptionKo,
		Integer percentile
) {
}
