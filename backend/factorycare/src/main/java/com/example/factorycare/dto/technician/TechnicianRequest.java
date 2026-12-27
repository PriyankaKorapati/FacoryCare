package com.example.factorycare.dto.technician;

import com.example.factorycare.enums.EmploymentStatus;
import com.example.factorycare.enums.TechnicianAvailability;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TechnicianRequest(
	@NotBlank(message = "Technician name is required")
	@Size(max = 120)
	String name,

	@NotBlank(message = "Email is required")
	@Email(message = "Valid email is required")
	@Size(max = 150)
	String email,

	@Size(max = 30)
	String phone,

	@NotBlank(message = "Specialization is required")
	@Size(max = 120)
	String specialization,

	@Min(value = 0, message = "Experience years must be 0 or greater")
	Integer experienceYears,

	TechnicianAvailability availability,

	EmploymentStatus employmentStatus,

	Long userId
) {
}
