package com.example.factorycare.dto.report;

public record MachineDowntimeRow(
	Long machineId,
	String machineCode,
	String machineName,
	String location,
	long breakdownCount,
	long resolvedCount,
	long ongoingCount,
	double totalDowntimeHours,
	double averageDowntimeHours
) {
}
