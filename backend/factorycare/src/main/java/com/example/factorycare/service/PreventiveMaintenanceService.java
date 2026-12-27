package com.example.factorycare.service;

import java.util.List;

import com.example.factorycare.dto.common.PagedResponse;
import com.example.factorycare.dto.preventive.PreventiveCompletionRequest;
import com.example.factorycare.dto.preventive.PreventiveMaintenanceRequest;
import com.example.factorycare.dto.preventive.PreventiveMaintenanceResponse;
import com.example.factorycare.enums.MaintenanceFrequency;
import com.example.factorycare.enums.PreventiveStatus;

public interface PreventiveMaintenanceService {

	PreventiveMaintenanceResponse createSchedule(PreventiveMaintenanceRequest request);

	PagedResponse<PreventiveMaintenanceResponse> getSchedules(
		String search,
		PreventiveStatus status,
		MaintenanceFrequency frequency,
		Long machineId,
		Long technicianId,
		int page,
		int size
	);

	List<PreventiveMaintenanceResponse> getUpcoming();

	List<PreventiveMaintenanceResponse> getOverdue();

	PreventiveMaintenanceResponse getById(Long id);

	PreventiveMaintenanceResponse updateSchedule(Long id, PreventiveMaintenanceRequest request);

	PreventiveMaintenanceResponse recordCompletion(Long id, PreventiveCompletionRequest request);

	void deleteSchedule(Long id);
}
