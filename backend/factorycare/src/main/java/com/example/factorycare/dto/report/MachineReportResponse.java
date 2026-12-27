package com.example.factorycare.dto.report;

import java.util.List;

import com.example.factorycare.dto.dashboard.ChartDataPoint;
import com.example.factorycare.dto.machine.MachineResponse;

public record MachineReportResponse(
	long totalMachines,
	long workingCount,
	long breakdownCount,
	long underMaintenanceCount,
	long inactiveCount,
	List<ChartDataPoint> statusSummary,
	List<ChartDataPoint> categorySummary,
	List<MachineResponse> machines
) {
}
