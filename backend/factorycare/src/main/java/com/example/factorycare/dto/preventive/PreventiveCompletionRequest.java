package com.example.factorycare.dto.preventive;

import java.time.LocalDate;

import jakarta.validation.constraints.Size;

public record PreventiveCompletionRequest(
	LocalDate completedDate,

	@Size(max = 2000)
	String inspectionNotes
) {
}
