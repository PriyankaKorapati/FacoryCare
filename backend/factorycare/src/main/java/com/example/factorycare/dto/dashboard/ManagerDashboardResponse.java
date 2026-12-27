package com.example.factorycare.dto.dashboard;

import java.util.List;

import com.example.factorycare.dto.breakdown.BreakdownResponse;
import com.example.factorycare.dto.history.MaintenanceHistoryResponse;
import com.example.factorycare.dto.preventive.PreventiveMaintenanceResponse;

public record ManagerDashboardResponse(
	long totalMachines,
	long machinesRequiringAttention,
	long pendingBreakdowns,
	long assignedTasks,
	long inProgressTasks,
	long availableTechnicians,
	long upcomingMaintenance,
	long overdueMaintenance,
	List<ChartDataPoint> machineStatusDistribution,
	List<ChartDataPoint> monthlyBreakdownTrends,
	List<ChartDataPoint> taskStatusDistribution,
	List<TechnicianWorkloadPoint> technicianWorkload,
	List<BreakdownResponse> recentBreakdowns,
	List<BreakdownResponse> criticalAlerts,
	List<PreventiveMaintenanceResponse> upcomingSchedules,
	List<MaintenanceHistoryResponse> recentActivities
) {
}
