package com.example.factorycare.dto.task;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.example.factorycare.entity.MaintenanceTask;
import com.example.factorycare.enums.TaskPriority;
import com.example.factorycare.enums.TaskStatus;

public record MaintenanceTaskResponse(
	Long id,
	String taskTitle,
	String description,
	Long machineId,
	String machineCode,
	String machineName,
	Long breakdownId,
	String breakdownTitle,
	Long assignedTechnicianId,
	String assignedTechnicianName,
	Long createdById,
	String createdByName,
	TaskPriority priority,
	TaskStatus status,
	String maintenanceNotes,
	LocalDate startDate,
	LocalDate dueDate,
	LocalDateTime completionDate,
	LocalDateTime createdAt,
	LocalDateTime updatedAt
) {
	public static MaintenanceTaskResponse from(MaintenanceTask t) {
		return new MaintenanceTaskResponse(
			t.getId(),
			t.getTaskTitle(),
			t.getDescription(),
			t.getMachine().getId(),
			t.getMachine().getMachineCode(),
			t.getMachine().getMachineName(),
			t.getBreakdown() != null ? t.getBreakdown().getId() : null,
			t.getBreakdown() != null ? t.getBreakdown().getTitle() : null,
			t.getAssignedTechnician() != null ? t.getAssignedTechnician().getId() : null,
			t.getAssignedTechnician() != null ? t.getAssignedTechnician().getName() : null,
			t.getCreatedBy().getId(),
			t.getCreatedBy().getFullName(),
			t.getPriority(),
			t.getStatus(),
			t.getMaintenanceNotes(),
			t.getStartDate(),
			t.getDueDate(),
			t.getCompletionDate(),
			t.getCreatedAt(),
			t.getUpdatedAt()
		);
	}
}
