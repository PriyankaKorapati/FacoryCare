package com.example.factorycare.dto.task;

import java.time.LocalDate;

import com.example.factorycare.enums.TaskPriority;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MaintenanceTaskCreateRequest(
	@NotBlank(message = "Task title is required")
	@Size(max = 180)
	String taskTitle,

	@Size(max = 2000)
	String description,

	@NotNull(message = "Machine is required")
	Long machineId,

	Long breakdownId,

	Long assignedTechnicianId,

	@NotNull(message = "Priority is required")
	TaskPriority priority,

	LocalDate startDate,

	LocalDate dueDate
) {
}
