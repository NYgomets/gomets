package com.gomets.savant.web.dto;

import java.util.List;

public record SavantProfileGroupResponse(
		String playerType,
		List<SavantMetricEntry> metrics
) {
}
