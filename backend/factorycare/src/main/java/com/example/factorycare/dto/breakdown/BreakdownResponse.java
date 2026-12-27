package com.example.factorycare.dto.breakdown;

import java.time.LocalDateTime;

import com.example.factorycare.entity.Breakdown;
import com.example.factorycare.enums.BreakdownStatus;
import com.example.factorycare.enums.Severity;

public record BreakdownResponse(
	Long id,
	Long machineId,
	String machineCode,
	String machineName,
	String machineLocation,
	Long reportedById,
	String reportedByName,
	Long assignedTechnicianId,
	String assignedTechnicianName,
	String title,
	String description,
	Severity severity,
	BreakdownStatus status,
	String resolutionNotes,
	LocalDateTime reportedAt,
	LocalDateTime resolvedAt,
	LocalDateTime createdAt,
	LocalDateTime updatedAt
) {
	public static BreakdownResponse from(Breakdown b) {
		return new BreakdownResponse(
			b.getId(),
			b.getMachine().getId(),
			b.getMachine().getMachineCode(),
			b.getMachine().getMachineName(),
			b.getMachine().getLocation(),
			b.getReportedBy().getId(),
			b.getReportedBy().getFullName(),
			b.getAssignedTechnician() != null ? b.getAssignedTechnician().getId() : null,
			b.getAssignedTechnician() != null ? b.getAssignedTechnician().getName() : null,
			b.getTitle(),
			b.getDescription(),
			b.getSeverity(),
			b.getStatus(),
			b.getResolutionNotes(),
			b.getReportedAt(),
			b.getResolvedAt(),
			b.getCreatedAt(),
			b.getUpdatedAt()
		);
	}
}
