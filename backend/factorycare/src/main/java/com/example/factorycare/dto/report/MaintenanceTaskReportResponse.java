package com.example.factorycare.dto.report;

import java.util.List;

import com.example.factorycare.dto.dashboard.ChartDataPoint;
import com.example.factorycare.dto.task.MaintenanceTaskResponse;

public record MaintenanceTaskReportResponse(
	long totalTasks,
	long pendingCount,
	long assignedCount,
	long inProgressCount,
	long completedCount,
	long cancelledCount,
	List<ChartDataPoint> prioritySummary,
	List<ChartDataPoint> statusSummary,
	List<MaintenanceTaskResponse> tasks
) {
}
