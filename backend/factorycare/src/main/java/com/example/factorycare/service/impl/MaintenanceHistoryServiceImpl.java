package com.example.factorycare.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.factorycare.dto.history.MaintenanceHistoryResponse;
import com.example.factorycare.entity.Machine;
import com.example.factorycare.entity.MaintenanceHistory;
import com.example.factorycare.entity.Technician;
import com.example.factorycare.entity.User;
import com.example.factorycare.enums.HistoryEventType;
import com.example.factorycare.repository.MaintenanceHistoryRepository;
import com.example.factorycare.service.MaintenanceHistoryService;

@Service
public class MaintenanceHistoryServiceImpl implements MaintenanceHistoryService {

	private final MaintenanceHistoryRepository historyRepository;

	public MaintenanceHistoryServiceImpl(MaintenanceHistoryRepository historyRepository) {
		this.historyRepository = historyRepository;
	}

	@Override
	@Transactional
	public void record(
			Machine machine,
			User performedBy,
			Technician technician,
			HistoryEventType eventType,
			String referenceType,
			Long referenceId,
			String summary,
			String notes,
			LocalDateTime performedAt) {
		MaintenanceHistory h = new MaintenanceHistory();
		h.setMachine(machine);
		h.setPerformedBy(performedBy);
		h.setTechnician(technician);
		h.setEventType(eventType);
		h.setReferenceType(referenceType);
		h.setReferenceId(referenceId);
		h.setSummary(summary);
		h.setNotes(notes);
		h.setPerformedAt(performedAt != null ? performedAt : LocalDateTime.now());
		historyRepository.save(h);
	}

	@Override
	@Transactional(readOnly = true)
	public List<MaintenanceHistoryResponse> getByMachine(Long machineId) {
		return historyRepository.findByMachineIdOrderByPerformedAtDesc(machineId)
			.stream()
			.map(MaintenanceHistoryResponse::from)
			.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<MaintenanceHistoryResponse> getRecent() {
		return historyRepository.findTop10ByOrderByPerformedAtDesc()
			.stream()
			.map(MaintenanceHistoryResponse::from)
			.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<MaintenanceHistoryResponse> getRecentByTechnician(Long technicianId) {
		return historyRepository.findTop10ByTechnicianIdOrderByPerformedAtDesc(technicianId)
			.stream()
			.map(MaintenanceHistoryResponse::from)
			.toList();
	}
}
