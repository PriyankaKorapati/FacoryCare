package com.example.factorycare.dto.machine;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.example.factorycare.entity.Machine;
import com.example.factorycare.enums.MachineStatus;

public record MachineResponse(
	Long id,
	String machineCode,
	String machineName,
	String category,
	String manufacturer,
	String modelNumber,
	String location,
	LocalDate installationDate,
	MachineStatus status,
	String description,
	LocalDateTime createdAt,
	LocalDateTime updatedAt
) {
	public static MachineResponse from(Machine machine) {
		return new MachineResponse(
			machine.getId(),
			machine.getMachineCode(),
			machine.getMachineName(),
			machine.getCategory(),
			machine.getManufacturer(),
			machine.getModelNumber(),
			machine.getLocation(),
			machine.getInstallationDate(),
			machine.getStatus(),
			machine.getDescription(),
			machine.getCreatedAt(),
			machine.getUpdatedAt()
		);
	}
}
