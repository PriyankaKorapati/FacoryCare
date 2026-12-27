package com.example.factorycare.dto.report;

import java.util.List;

import com.example.factorycare.dto.breakdown.BreakdownResponse;
import com.example.factorycare.dto.dashboard.ChartDataPoint;

public record BreakdownReportResponse(
	long totalBreakdowns,
	long openCount,
	long resolvedCount,
	long criticalCount,
	double averageResolutionHours,
	List<ChartDataPoint> severitySummary,
	List<ChartDataPoint> statusSummary,
	List<BreakdownResponse> breakdowns
) {
}
