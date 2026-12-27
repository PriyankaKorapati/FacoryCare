package com.example.factorycare.dto.technician;

import java.time.LocalDateTime;

import com.example.factorycare.entity.Technician;
import com.example.factorycare.enums.EmploymentStatus;
import com.example.factorycare.enums.TechnicianAvailability;

public record TechnicianResponse(
	Long id,
	Long userId,
	String name,
	String email,
	String phone,
	String specialization,
	Integer experienceYears,
	TechnicianAvailability availability,
	EmploymentStatus employmentStatus,
	long activeTaskCount,
	long completedTaskCount,
	LocalDateTime createdAt,
	LocalDateTime updatedAt
) {
	public static TechnicianResponse from(Technician tech, long activeTasks, long completedTasks) {
		return new TechnicianResponse(
			tech.getId(),
			tech.getUser() != null ? tech.getUser().getId() : null,
			tech.getName(),
			tech.getEmail(),
			tech.getPhone(),
			tech.getSpecialization(),
			tech.getExperienceYears(),
			tech.getAvailability(),
			tech.getEmploymentStatus(),
			activeTasks,
			completedTasks,
			tech.getCreatedAt(),
			tech.getUpdatedAt()
		);
	}
}
