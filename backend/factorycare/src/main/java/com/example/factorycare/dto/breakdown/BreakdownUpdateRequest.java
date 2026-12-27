package com.example.factorycare.dto.breakdown;

import com.example.factorycare.enums.BreakdownStatus;
import com.example.factorycare.enums.Severity;

import jakarta.validation.constraints.Size;

public record BreakdownUpdateRequest(
	@Size(max = 150)
	String title,

	@Size(max = 2000)
	String description,

	Severity severity,

	BreakdownStatus status,

	Long assignedTechnicianId,

	@Size(max = 2000)
	String resolutionNotes
) {
}
