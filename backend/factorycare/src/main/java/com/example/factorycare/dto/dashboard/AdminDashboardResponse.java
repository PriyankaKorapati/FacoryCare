package com.example.factorycare.dto.dashboard;

import java.util.List;

import com.example.factorycare.dto.breakdown.BreakdownResponse;
import com.example.factorycare.dto.history.MaintenanceHistoryResponse;
import com.example.factorycare.dto.preventive.PreventiveMaintenanceResponse;

public record AdminDashboardResponse(
	long totalMachines,
	long operationalMachines,
	long breakdownMachines,
	long underMaintenanceMachines,
	long inactiveMachines,
	long totalTechnicians,
	long availableTechnicians,
	long pendingTasks,
	long inProgressTasks,
	long completedTasks,
	long openBreakdowns,
	long criticalBreakdowns,
	long upcomingPreventiveMaintenance,
	long overduePreventiveMaintenance,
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
