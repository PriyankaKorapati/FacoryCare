package com.example.factorycare.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.factorycare.dto.common.PagedResponse;
import com.example.factorycare.dto.preventive.PreventiveCompletionRequest;
import com.example.factorycare.dto.preventive.PreventiveMaintenanceRequest;
import com.example.factorycare.dto.preventive.PreventiveMaintenanceResponse;
import com.example.factorycare.entity.Machine;
import com.example.factorycare.entity.PreventiveMaintenance;
import com.example.factorycare.entity.Technician;
import com.example.factorycare.entity.User;
import com.example.factorycare.enums.HistoryEventType;
import com.example.factorycare.enums.MaintenanceFrequency;
import com.example.factorycare.enums.NotificationType;
import com.example.factorycare.enums.PreventiveStatus;
import com.example.factorycare.exception.ResourceNotFoundException;
import com.example.factorycare.repository.MachineRepository;
import com.example.factorycare.repository.PreventiveMaintenanceRepository;
import com.example.factorycare.repository.TechnicianRepository;
import com.example.factorycare.security.CurrentUserProvider;
import com.example.factorycare.service.MaintenanceHistoryService;
import com.example.factorycare.service.NotificationService;
import com.example.factorycare.service.PreventiveMaintenanceService;

@Service
public class PreventiveMaintenanceServiceImpl implements PreventiveMaintenanceService {

	private final PreventiveMaintenanceRepository pmRepository;
	private final MachineRepository machineRepository;
	private final TechnicianRepository technicianRepository;
	private final CurrentUserProvider currentUserProvider;
	private final MaintenanceHistoryService historyService;
	private final NotificationService notificationService;

	public PreventiveMaintenanceServiceImpl(
			PreventiveMaintenanceRepository pmRepository,
			MachineRepository machineRepository,
			TechnicianRepository technicianRepository,
			CurrentUserProvider currentUserProvider,
			MaintenanceHistoryService historyService,
			NotificationService notificationService) {
		this.pmRepository = pmRepository;
		this.machineRepository = machineRepository;
		this.technicianRepository = technicianRepository;
		this.currentUserProvider = currentUserProvider;
		this.historyService = historyService;
		this.notificationService = notificationService;
	}

	@Override
	@Transactional
	public PreventiveMaintenanceResponse createSchedule(PreventiveMaintenanceRequest request) {
		PreventiveMaintenance pm = new PreventiveMaintenance();
		applyRequest(request, pm);
		pm.setStatus(pm.getNextMaintenanceDate().isBefore(LocalDate.now())
			? PreventiveStatus.OVERDUE
			: PreventiveStatus.SCHEDULED);
		PreventiveMaintenance saved = pmRepository.save(pm);

		if (saved.getAssignedTechnician() != null && saved.getAssignedTechnician().getUser() != null) {
			notificationService.notifyUser(
				saved.getAssignedTechnician().getUser(),
				NotificationType.PREVENTIVE_UPCOMING,
				"PM Scheduled: " + saved.getTitle(),
				"Preventive maintenance on " + saved.getMachine().getMachineCode() + " due " + saved.getNextMaintenanceDate() + ".",
				"PREVENTIVE",
				saved.getId()
			);
		}
		return PreventiveMaintenanceResponse.from(saved);
	}

	@Override
	@Transactional(readOnly = true)
	public PagedResponse<PreventiveMaintenanceResponse> getSchedules(
			String search,
			PreventiveStatus status,
			MaintenanceFrequency frequency,
			Long machineId,
			Long technicianId,
			int page,
			int size) {
		PageRequest pageable = PageRequest.of(
			Math.max(page, 0),
			Math.min(Math.max(size, 1), 100),
			Sort.by(Sort.Direction.ASC, "nextMaintenanceDate")
		);
		Page<PreventiveMaintenanceResponse> mapped = pmRepository
			.searchSchedules(blankToNull(search), status, frequency, machineId, technicianId, pageable)
			.map(PreventiveMaintenanceResponse::from);
		return PagedResponse.from(mapped);
	}

	@Override
	@Transactional(readOnly = true)
	public List<PreventiveMaintenanceResponse> getUpcoming() {
		return pmRepository
			.findTop6ByNextMaintenanceDateGreaterThanEqualOrderByNextMaintenanceDateAsc(LocalDate.now())
			.stream()
			.map(PreventiveMaintenanceResponse::from)
			.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<PreventiveMaintenanceResponse> getOverdue() {
		return pmRepository
			.findByNextMaintenanceDateBeforeAndStatusNotOrderByNextMaintenanceDateAsc(LocalDate.now(), PreventiveStatus.COMPLETED)
			.stream()
			.map(PreventiveMaintenanceResponse::from)
			.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public PreventiveMaintenanceResponse getById(Long id) {
		return PreventiveMaintenanceResponse.from(findDetailedOrThrow(id));
	}

	@Override
	@Transactional
	public PreventiveMaintenanceResponse updateSchedule(Long id, PreventiveMaintenanceRequest request) {
		PreventiveMaintenance pm = findDetailedOrThrow(id);
		applyRequest(request, pm);
		pm.setStatus(pm.getNextMaintenanceDate().isBefore(LocalDate.now())
			? PreventiveStatus.OVERDUE
			: PreventiveStatus.SCHEDULED);
		return PreventiveMaintenanceResponse.from(pmRepository.save(pm));
	}

	@Override
	@Transactional
	public PreventiveMaintenanceResponse recordCompletion(Long id, PreventiveCompletionRequest request) {
		PreventiveMaintenance pm = findDetailedOrThrow(id);
		User actor = currentUserProvider.getCurrentUser();
		LocalDate completedDate = request != null && request.completedDate() != null
			? request.completedDate()
			: LocalDate.now();
		String notes = request != null ? blankToNull(request.inspectionNotes()) : null;

		pm.setLastCompletedDate(completedDate);
		pm.setLastInspectionNotes(notes);
		pm.setNextMaintenanceDate(calculateNextDate(completedDate, pm.getFrequency()));
		pm.setStatus(PreventiveStatus.SCHEDULED);

		PreventiveMaintenance saved = pmRepository.save(pm);

		historyService.record(
			saved.getMachine(),
			actor,
			saved.getAssignedTechnician(),
			HistoryEventType.PREVENTIVE_COMPLETED,
			"PREVENTIVE",
			saved.getId(),
			"Preventive inspection completed: " + saved.getTitle() + " (next due " + saved.getNextMaintenanceDate() + ")",
			notes,
			LocalDateTime.now()
		);

		return PreventiveMaintenanceResponse.from(saved);
	}

	@Override
	@Transactional
	public void deleteSchedule(Long id) {
		PreventiveMaintenance pm = findDetailedOrThrow(id);
		pmRepository.delete(pm);
	}

	private void applyRequest(PreventiveMaintenanceRequest request, PreventiveMaintenance pm) {
		Machine machine = machineRepository.findById(request.machineId())
			.orElseThrow(() -> new ResourceNotFoundException("Machine not found with id: " + request.machineId()));
		pm.setMachine(machine);

		if (request.assignedTechnicianId() != null) {
			Technician tech = technicianRepository.findById(request.assignedTechnicianId())
				.orElseThrow(() -> new ResourceNotFoundException("Technician not found with id: " + request.assignedTechnicianId()));
			pm.setAssignedTechnician(tech);
		} else {
			pm.setAssignedTechnician(null);
		}

		pm.setTitle(request.title().trim());
		pm.setDescription(request.description().trim());
		pm.setFrequency(request.frequency());
		pm.setNextMaintenanceDate(request.nextMaintenanceDate());
	}

	private LocalDate calculateNextDate(LocalDate fromDate, MaintenanceFrequency frequency) {
		return switch (frequency) {
			case WEEKLY -> fromDate.plusWeeks(1);
			case MONTHLY -> fromDate.plusMonths(1);
			case QUARTERLY -> fromDate.plusMonths(3);
			case HALF_YEARLY -> fromDate.plusMonths(6);
			case YEARLY -> fromDate.plusYears(1);
		};
	}

	private PreventiveMaintenance findDetailedOrThrow(Long id) {
		return pmRepository.findDetailedById(id)
			.orElseThrow(() -> new ResourceNotFoundException("Preventive maintenance schedule not found with id: " + id));
	}

	private String blankToNull(String val) {
		if (val == null) {
			return null;
		}
		String t = val.trim();
		return t.isEmpty() ? null : t;
	}
}
