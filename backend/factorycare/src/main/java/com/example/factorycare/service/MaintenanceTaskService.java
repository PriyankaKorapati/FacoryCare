package com.example.factorycare.service;

import com.example.factorycare.dto.common.PagedResponse;
import com.example.factorycare.dto.task.MaintenanceTaskCreateRequest;
import com.example.factorycare.dto.task.MaintenanceTaskResponse;
import com.example.factorycare.dto.task.MaintenanceTaskUpdateRequest;
import com.example.factorycare.enums.TaskPriority;
import com.example.factorycare.enums.TaskStatus;

public interface MaintenanceTaskService {

	MaintenanceTaskResponse createTask(MaintenanceTaskCreateRequest request);

	PagedResponse<MaintenanceTaskResponse> getTasks(
		String search,
		TaskStatus status,
		TaskPriority priority,
		Long machineId,
		Long technicianId,
		int page,
		int size
	);

	MaintenanceTaskResponse getTaskById(Long id);

	MaintenanceTaskResponse updateTask(Long id, MaintenanceTaskUpdateRequest request);

	void deleteTask(Long id);
}
