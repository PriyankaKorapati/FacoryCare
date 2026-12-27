package com.example.factorycare.dto.breakdown;

import com.example.factorycare.enums.Severity;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BreakdownCreateRequest(
	@NotNull(message = "Machine is required")
	Long machineId,

	@NotBlank(message = "Title is required")
	@Size(max = 150)
	String title,

	@NotBlank(message = "Description is required")
	@Size(max = 2000)
	String description,

	@NotNull(message = "Severity is required")
	Severity severity
) {
}
