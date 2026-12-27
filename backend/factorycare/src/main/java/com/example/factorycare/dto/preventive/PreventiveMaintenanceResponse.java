package com.example.factorycare.dto.preventive;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.example.factorycare.entity.PreventiveMaintenance;
import com.example.factorycare.enums.MaintenanceFrequency;
import com.example.factorycare.enums.PreventiveStatus;

public record PreventiveMaintenanceResponse(
	Long id,
	Long machineId,
	String machineCode,
	String machineName,
	String machineLocation,
	Long assignedTechnicianId,
	String assignedTechnicianName,
	String title,
	String description,
	MaintenanceFrequency frequency,
	LocalDate nextMaintenanceDate,
	LocalDate lastCompletedDate,
	String lastInspectionNotes,
	PreventiveStatus status,
	boolean overdue,
	LocalDateTime createdAt,
	LocalDateTime updatedAt
) {
	public static PreventiveMaintenanceResponse from(PreventiveMaintenance pm) {
		boolean isOverdue = pm.getNextMaintenanceDate() != null
			&& pm.getNextMaintenanceDate().isBefore(LocalDate.now())
			&& pm.getStatus() != PreventiveStatus.COMPLETED;
		PreventiveStatus effectiveStatus = isOverdue ? PreventiveStatus.OVERDUE : pm.getStatus();
		return new PreventiveMaintenanceResponse(
			pm.getId(),
			pm.getMachine().getId(),
			pm.getMachine().getMachineCode(),
			pm.getMachine().getMachineName(),
			pm.getMachine().getLocation(),
			pm.getAssignedTechnician() != null ? pm.getAssignedTechnician().getId() : null,
			pm.getAssignedTechnician() != null ? pm.getAssignedTechnician().getName() : null,
			pm.getTitle(),
			pm.getDescription(),
			pm.getFrequency(),
			pm.getNextMaintenanceDate(),
			pm.getLastCompletedDate(),
			pm.getLastInspectionNotes(),
			effectiveStatus,
			isOverdue,
			pm.getCreatedAt(),
			pm.getUpdatedAt()
		);
	}
}
