package com.example.factorycare.service;

import java.time.LocalDateTime;
import java.util.List;

import com.example.factorycare.dto.history.MaintenanceHistoryResponse;
import com.example.factorycare.entity.Machine;
import com.example.factorycare.entity.Technician;
import com.example.factorycare.entity.User;
import com.example.factorycare.enums.HistoryEventType;

public interface MaintenanceHistoryService {

	void record(
		Machine machine,
		User performedBy,
		Technician technician,
		HistoryEventType eventType,
		String referenceType,
		Long referenceId,
		String summary,
		String notes,
		LocalDateTime performedAt
	);

	List<MaintenanceHistoryResponse> getByMachine(Long machineId);

	List<MaintenanceHistoryResponse> getRecent();

	List<MaintenanceHistoryResponse> getRecentByTechnician(Long technicianId);
}
