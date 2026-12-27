package com.example.factorycare.dto.report;

import com.example.factorycare.enums.EmploymentStatus;
import com.example.factorycare.enums.TechnicianAvailability;

public record TechnicianPerformanceRow(
	Long technicianId,
	String name,
	String specialization,
	TechnicianAvailability availability,
	EmploymentStatus employmentStatus,
	long assignedTasks,
	long inProgressTasks,
	long completedTasks,
	double completionRatePercent
) {
}
