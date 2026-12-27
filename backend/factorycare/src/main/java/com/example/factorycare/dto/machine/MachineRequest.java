package com.example.factorycare.dto.machine;

import java.time.LocalDate;

import com.example.factorycare.enums.MachineStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class MachineRequest {

	@NotBlank(message = "Machine code is required")
	@Size(max = 50, message = "Machine code must not exceed 50 characters")
	private String machineCode;

	@NotBlank(message = "Machine name is required")
	@Size(max = 150, message = "Machine name must not exceed 150 characters")
	private String machineName;

	@NotBlank(message = "Category is required")
	@Size(max = 100, message = "Category must not exceed 100 characters")
	private String category;

	@Size(max = 100, message = "Manufacturer must not exceed 100 characters")
	private String manufacturer;

	@Size(max = 100, message = "Model number must not exceed 100 characters")
	private String modelNumber;

	@NotBlank(message = "Location is required")
	@Size(max = 150, message = "Location must not exceed 150 characters")
	private String location;

	private LocalDate installationDate;

	private MachineStatus status;

	@Size(max = 1000, message = "Description must not exceed 1000 characters")
	private String description;

	public String getMachineCode() {
		return machineCode;
	}

	public void setMachineCode(String machineCode) {
		this.machineCode = machineCode;
	}

	public String getMachineName() {
		return machineName;
	}

	public void setMachineName(String machineName) {
		this.machineName = machineName;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public String getManufacturer() {
		return manufacturer;
	}

	public void setManufacturer(String manufacturer) {
		this.manufacturer = manufacturer;
	}

	public String getModelNumber() {
		return modelNumber;
	}

	public void setModelNumber(String modelNumber) {
		this.modelNumber = modelNumber;
	}

	public String getLocation() {
		return location;
	}

	public void setLocation(String location) {
		this.location = location;
	}

	public LocalDate getInstallationDate() {
		return installationDate;
	}

	public void setInstallationDate(LocalDate installationDate) {
		this.installationDate = installationDate;
	}

	public MachineStatus getStatus() {
		return status;
	}

	public void setStatus(MachineStatus status) {
		this.status = status;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}
}
