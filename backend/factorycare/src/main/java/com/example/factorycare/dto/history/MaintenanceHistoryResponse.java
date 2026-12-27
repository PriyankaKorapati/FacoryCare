package com.example.factorycare.dto.history;

import java.time.LocalDateTime;

import com.example.factorycare.entity.MaintenanceHistory;
import com.example.factorycare.enums.HistoryEventType;

public record MaintenanceHistoryResponse(
	Long id,
	Long machineId,
	String machineCode,
	String machineName,
	Long performedById,
	String performedByName,
	Long technicianId,
	String technicianName,
	HistoryEventType eventType,
	String referenceType,
	Long referenceId,
	String summary,
	String notes,
	LocalDateTime performedAt
) {
	public static MaintenanceHistoryResponse from(MaintenanceHistory h) {
		return new MaintenanceHistoryResponse(
			h.getId(),
			h.getMachine().getId(),
			h.getMachine().getMachineCode(),
			h.getMachine().getMachineName(),
			h.getPerformedBy() != null ? h.getPerformedBy().getId() : null,
			h.getPerformedBy() != null ? h.getPerformedBy().getFullName() : null,
			h.getTechnician() != null ? h.getTechnician().getId() : null,
			h.getTechnician() != null ? h.getTechnician().getName() : null,
			h.getEventType(),
			h.getReferenceType(),
			h.getReferenceId(),
			h.getSummary(),
			h.getNotes(),
			h.getPerformedAt()
		);
	}
}
