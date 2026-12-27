package com.example.factorycare.dto.user;

import com.example.factorycare.enums.Role;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UserCreateRequest(
	@NotBlank(message = "Full name is required")
	@Size(max = 120)
	String fullName,

	@NotBlank(message = "Email is required")
	@Email(message = "Please provide a valid email address")
	@Size(max = 150)
	String email,

	@NotBlank(message = "Password is required")
	@Size(min = 6, max = 100)
	String password,

	@NotNull(message = "Role is required")
	Role role,

	@Size(max = 100)
	String department,

	Boolean active,

	@Size(max = 120)
	String specialization,

	@Size(max = 30)
	String phone
) {
}
