package com.example.factorycare.dto.task;

import java.time.LocalDate;

import com.example.factorycare.enums.TaskPriority;
import com.example.factorycare.enums.TaskStatus;

import jakarta.validation.constraints.Size;

public record MaintenanceTaskUpdateRequest(
	@Size(max = 180)
	String taskTitle,

	@Size(max = 2000)
	String description,

	Long assignedTechnicianId,

	TaskPriority priority,

	TaskStatus status,

	@Size(max = 2000)
	String maintenanceNotes,

	LocalDate startDate,

	LocalDate dueDate
) {
}
