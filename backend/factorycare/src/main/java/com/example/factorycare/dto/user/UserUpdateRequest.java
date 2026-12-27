package com.example.factorycare.dto.user;

import com.example.factorycare.enums.Role;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
	@NotBlank(message = "Full name is required")
	@Size(max = 120)
	String fullName,

	@NotNull(message = "Role is required")
	Role role,

	@Size(max = 100)
	String department,

	@NotNull(message = "Active flag is required")
	Boolean active
) {
}
