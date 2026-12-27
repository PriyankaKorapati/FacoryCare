package com.example.factorycare.dto.dashboard;

public record TechnicianWorkloadPoint(
	Long technicianId,
	String technicianName,
	long activeTasks,
	long completedTasks
) {
}
