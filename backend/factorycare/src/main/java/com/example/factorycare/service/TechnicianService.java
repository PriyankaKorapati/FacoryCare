package com.example.factorycare.service;

import java.util.List;

import com.example.factorycare.dto.common.PagedResponse;
import com.example.factorycare.dto.history.MaintenanceHistoryResponse;
import com.example.factorycare.dto.task.MaintenanceTaskResponse;
import com.example.factorycare.dto.technician.TechnicianRequest;
import com.example.factorycare.dto.technician.TechnicianResponse;
import com.example.factorycare.enums.EmploymentStatus;
import com.example.factorycare.enums.TechnicianAvailability;

public interface TechnicianService {

	TechnicianResponse createTechnician(TechnicianRequest request);

	PagedResponse<TechnicianResponse> getTechnicians(
		String search,
		TechnicianAvailability availability,
		EmploymentStatus employmentStatus,
		String specialization,
		int page,
		int size
	);

	List<TechnicianResponse> getActiveTechnicians();

	TechnicianResponse getTechnicianById(Long id);

	TechnicianResponse updateTechnician(Long id, TechnicianRequest request);

	void deleteTechnician(Long id);

	List<String> getSpecializations();

	List<MaintenanceTaskResponse> getTechnicianTasks(Long technicianId);

	List<MaintenanceHistoryResponse> getTechnicianHistory(Long technicianId);
}
