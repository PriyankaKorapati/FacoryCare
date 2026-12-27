package com.example.factorycare.dto.preventive;

import java.time.LocalDate;

import com.example.factorycare.enums.MaintenanceFrequency;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PreventiveMaintenanceRequest(
	@NotNull(message = "Machine is required")
	Long machineId,

	Long assignedTechnicianId,

	@NotBlank(message = "Title is required")
	@Size(max = 180)
	String title,

	@NotBlank(message = "Description is required")
	@Size(max = 2000)
	String description,

	@NotNull(message = "Frequency is required")
	MaintenanceFrequency frequency,

	@NotNull(message = "Next maintenance date is required")
	LocalDate nextMaintenanceDate
) {
}
