package com.example.factorycare.dto.user;

import java.time.LocalDateTime;

import com.example.factorycare.entity.User;
import com.example.factorycare.enums.Role;

public record UserResponse(
	Long id,
	String fullName,
	String email,
	Role role,
	boolean active,
	String department,
	Long technicianId,
	LocalDateTime createdAt,
	LocalDateTime updatedAt
) {
	public static UserResponse from(User user, Long technicianId) {
		return new UserResponse(
			user.getId(),
			user.getFullName(),
			user.getEmail(),
			user.getRole(),
			user.isActive(),
			user.getDepartment(),
			technicianId,
			user.getCreatedAt(),
			user.getUpdatedAt()
		);
	}
}
