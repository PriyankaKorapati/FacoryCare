package com.example.factorycare.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
	@NotBlank(message = "Full name is required")
	@Size(max = 120, message = "Full name must not exceed 120 characters")
	String fullName,

	@NotBlank(message = "Email is required")
	@Email(message = "Please provide a valid email address")
	@Size(max = 150, message = "Email must not exceed 150 characters")
	String email,

	@NotBlank(message = "Password is required")
	@Size(min = 6, max = 100, message = "Password must be between 6 and 100 characters")
	String password,

	@Size(max = 100, message = "Department must not exceed 100 characters")
	String department,

	@Size(max = 120, message = "Specialization must not exceed 120 characters")
	String specialization,

	@Size(max = 30, message = "Phone must not exceed 30 characters")
	String phone
) {
}
