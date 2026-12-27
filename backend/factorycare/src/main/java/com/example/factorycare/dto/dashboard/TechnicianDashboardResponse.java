package com.example.factorycare.dto.dashboard;

import java.util.List;

import com.example.factorycare.dto.history.MaintenanceHistoryResponse;
import com.example.factorycare.dto.task.MaintenanceTaskResponse;

public record TechnicianDashboardResponse(
	Long technicianId,
	String technicianName,
	long totalAssignedTasks,
	long pendingTasks,
	long inProgressTasks,
	long completedTasks,
	List<ChartDataPoint> taskStatusDistribution,
	List<MaintenanceTaskResponse> upcomingTasks,
	List<MaintenanceHistoryResponse> recentWorkHistory
) {
}
