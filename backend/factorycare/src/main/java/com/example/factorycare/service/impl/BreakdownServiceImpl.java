package com.example.factorycare.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.factorycare.dto.breakdown.BreakdownCreateRequest;
import com.example.factorycare.dto.breakdown.BreakdownResponse;
import com.example.factorycare.dto.breakdown.BreakdownUpdateRequest;
import com.example.factorycare.dto.common.PagedResponse;
import com.example.factorycare.entity.Breakdown;
import com.example.factorycare.entity.Machine;
import com.example.factorycare.entity.Technician;
import com.example.factorycare.entity.User;
import com.example.factorycare.enums.BreakdownStatus;
import com.example.factorycare.enums.HistoryEventType;
import com.example.factorycare.enums.MachineStatus;
import com.example.factorycare.enums.NotificationType;
import com.example.factorycare.enums.Role;
import com.example.factorycare.enums.Severity;
import com.example.factorycare.enums.TaskStatus;
import com.example.factorycare.exception.ForbiddenException;
import com.example.factorycare.exception.ResourceNotFoundException;
import com.example.factorycare.repository.BreakdownRepository;
import com.example.factorycare.repository.MachineRepository;
import com.example.factorycare.repository.MaintenanceTaskRepository;
import com.example.factorycare.repository.TechnicianRepository;
import com.example.factorycare.security.CurrentUserProvider;
import com.example.factorycare.service.BreakdownService;
import com.example.factorycare.service.MaintenanceHistoryService;
import com.example.factorycare.service.NotificationService;

@Service
public class BreakdownServiceImpl implements BreakdownService {

	private static final List<BreakdownStatus> OPEN_BREAKDOWN_STATUSES = List.of(
		BreakdownStatus.REPORTED,
		BreakdownStatus.ACKNOWLEDGED,
		BreakdownStatus.ASSIGNED,
		BreakdownStatus.IN_PROGRESS
	);
	private static final List<TaskStatus> ACTIVE_TASK_STATUSES = List.of(
		TaskStatus.PENDING, TaskStatus.ASSIGNED, TaskStatus.IN_PROGRESS
	);

	private final BreakdownRepository breakdownRepository;
	private final MachineRepository machineRepository;
	private final TechnicianRepository technicianRepository;
	private final MaintenanceTaskRepository taskRepository;
	private final CurrentUserProvider currentUserProvider;
	private final MaintenanceHistoryService historyService;
	private final NotificationService notificationService;

	public BreakdownServiceImpl(
			BreakdownRepository breakdownRepository,
			MachineRepository machineRepository,
			TechnicianRepository technicianRepository,
			MaintenanceTaskRepository taskRepository,
			CurrentUserProvider currentUserProvider,
			MaintenanceHistoryService historyService,
			NotificationService notificationService) {
		this.breakdownRepository = breakdownRepository;
		this.machineRepository = machineRepository;
		this.technicianRepository = technicianRepository;
		this.taskRepository = taskRepository;
		this.currentUserProvider = currentUserProvider;
		this.historyService = historyService;
		this.notificationService = notificationService;
	}

	@Override
	@Transactional
	public BreakdownResponse createBreakdown(BreakdownCreateRequest request) {
		Machine machine = machineRepository.findById(request.machineId())
			.orElseThrow(() -> new ResourceNotFoundException("Machine not found with id: " + request.machineId()));
		User reporter = currentUserProvider.getCurrentUser();

		Breakdown breakdown = new Breakdown();
		breakdown.setMachine(machine);
		breakdown.setReportedBy(reporter);
		breakdown.setTitle(request.title().trim());
		breakdown.setDescription(request.description().trim());
		breakdown.setSeverity(request.severity());
		breakdown.setStatus(BreakdownStatus.REPORTED);
		breakdown.setReportedAt(LocalDateTime.now());
		Breakdown saved = breakdownRepository.save(breakdown);

		// Keep machine status consistent with newly reported breakdown
		if (machine.getStatus() != MachineStatus.INACTIVE) {
			machine.setStatus(MachineStatus.BREAKDOWN);
			machineRepository.save(machine);
		}

		historyService.record(
			machine,
			reporter,
			null,
			HistoryEventType.BREAKDOWN_REPORTED,
			"BREAKDOWN",
			saved.getId(),
			"Breakdown reported (" + saved.getSeverity() + "): " + saved.getTitle(),
			saved.getDescription(),
			saved.getReportedAt()
		);

		NotificationType notifType = saved.getSeverity() == Severity.CRITICAL
			? NotificationType.CRITICAL_BREAKDOWN
			: NotificationType.BREAKDOWN_REPORTED;
		notificationService.notifyRoles(
			List.of(Role.ADMIN, Role.MANAGER),
			notifType,
			(saved.getSeverity() == Severity.CRITICAL ? "CRITICAL Breakdown: " : "New Breakdown: ") + machine.getMachineName(),
			reporter.getFullName() + " reported \"" + saved.getTitle() + "\" on " + machine.getMachineCode() + ".",
			"BREAKDOWN",
			saved.getId()
		);

		return BreakdownResponse.from(saved);
	}

	@Override
	@Transactional(readOnly = true)
	public PagedResponse<BreakdownResponse> getBreakdowns(
			String search,
			BreakdownStatus status,
			Severity severity,
			Long machineId,
			LocalDate fromDate,
			LocalDate toDate,
			int page,
			int size) {
		PageRequest pageable = PageRequest.of(
			Math.max(page, 0),
			Math.min(Math.max(size, 1), 100),
			Sort.by(Sort.Direction.DESC, "reportedAt")
		);
		LocalDateTime fromDt = fromDate != null ? fromDate.atStartOfDay() : null;
		LocalDateTime toDt = toDate != null ? toDate.atTime(LocalTime.MAX) : null;
		Page<BreakdownResponse> mapped = breakdownRepository
			.searchBreakdowns(blankToNull(search), status, severity, machineId, fromDt, toDt, pageable)
			.map(BreakdownResponse::from);
		return PagedResponse.from(mapped);
	}

	@Override
	@Transactional(readOnly = true)
	public BreakdownResponse getBreakdownById(Long id) {
		return BreakdownResponse.from(findDetailedOrThrow(id));
	}

	@Override
	@Transactional
	public BreakdownResponse updateBreakdown(Long id, BreakdownUpdateRequest request) {
		Breakdown breakdown = findDetailedOrThrow(id);
		User actor = currentUserProvider.getCurrentUser();
		Machine machine = breakdown.getMachine();
		BreakdownStatus previousStatus = breakdown.getStatus();
		Technician previousTech = breakdown.getAssignedTechnician();

		if (actor.getRole() == Role.TECHNICIAN) {
			Technician selfTech = technicianRepository.findByUserId(actor.getId()).orElse(null);
			if (selfTech == null || breakdown.getAssignedTechnician() == null
					|| !breakdown.getAssignedTechnician().getId().equals(selfTech.getId())) {
				throw new ForbiddenException("You can only update breakdowns assigned to you.");
			}
			if (request.status() != null
					&& request.status() != BreakdownStatus.IN_PROGRESS
					&& request.status() != BreakdownStatus.RESOLVED) {
				throw new ForbiddenException("Technicians can only set breakdown status to IN_PROGRESS or RESOLVED.");
			}
			if (request.status() != null) {
				breakdown.setStatus(request.status());
			}
			if (request.resolutionNotes() != null) {
				breakdown.setResolutionNotes(blankToNull(request.resolutionNotes()));
			}
		} else {
			if (request.title() != null && !request.title().isBlank()) {
				breakdown.setTitle(request.title().trim());
			}
			if (request.description() != null && !request.description().isBlank()) {
				breakdown.setDescription(request.description().trim());
			}
			if (request.severity() != null) {
				breakdown.setSeverity(request.severity());
			}
			if (request.resolutionNotes() != null) {
				breakdown.setResolutionNotes(blankToNull(request.resolutionNotes()));
			}

			if (request.assignedTechnicianId() != null) {
				Technician tech = technicianRepository.findById(request.assignedTechnicianId())
					.orElseThrow(() -> new ResourceNotFoundException("Technician not found with id: " + request.assignedTechnicianId()));
				breakdown.setAssignedTechnician(tech);
				if (request.status() == null && (previousStatus == BreakdownStatus.REPORTED || previousStatus == BreakdownStatus.ACKNOWLEDGED)) {
					breakdown.setStatus(BreakdownStatus.ASSIGNED);
				}
				if (machine.getStatus() == MachineStatus.BREAKDOWN) {
					machine.setStatus(MachineStatus.UNDER_MAINTENANCE);
					machineRepository.save(machine);
				}
				if ((previousTech == null || !previousTech.getId().equals(tech.getId())) && tech.getUser() != null) {
					notificationService.notifyUser(
						tech.getUser(),
						NotificationType.TASK_ASSIGNED,
						"Breakdown Assigned: " + machine.getMachineName(),
						"You have been assigned breakdown \"" + breakdown.getTitle() + "\" on " + machine.getMachineCode() + ".",
						"BREAKDOWN",
						breakdown.getId()
					);
				}
			}

			if (request.status() != null) {
				breakdown.setStatus(request.status());
			}
		}

		BreakdownStatus newStatus = breakdown.getStatus();
		if (newStatus == BreakdownStatus.IN_PROGRESS && machine.getStatus() != MachineStatus.INACTIVE) {
			machine.setStatus(MachineStatus.UNDER_MAINTENANCE);
			machineRepository.save(machine);
		}

		boolean newlyResolved = (newStatus == BreakdownStatus.RESOLVED || newStatus == BreakdownStatus.CLOSED)
			&& breakdown.getResolvedAt() == null;
		if (newlyResolved) {
			breakdown.setResolvedAt(LocalDateTime.now());
		}

		// Save before querying open breakdowns so machine status restoration is deterministic
		Breakdown saved = breakdownRepository.saveAndFlush(breakdown);

		if (newlyResolved) {
			historyService.record(
				machine,
				actor,
				saved.getAssignedTechnician(),
				HistoryEventType.BREAKDOWN_RESOLVED,
				"BREAKDOWN",
				saved.getId(),
				"Breakdown resolved: " + saved.getTitle(),
				saved.getResolutionNotes(),
				saved.getResolvedAt()
			);
			notificationService.notifyRoles(
				List.of(Role.ADMIN, Role.MANAGER),
				NotificationType.TASK_UPDATED,
				"Breakdown Resolved: " + machine.getMachineName(),
				actor.getFullName() + " resolved \"" + saved.getTitle() + "\" on " + machine.getMachineCode() + ".",
				"BREAKDOWN",
				saved.getId()
			);
		} else if (newStatus != previousStatus) {
			historyService.record(
				machine,
				actor,
				saved.getAssignedTechnician(),
				HistoryEventType.MACHINE_STATUS_CHANGED,
				"BREAKDOWN",
				saved.getId(),
				"Breakdown status changed (" + previousStatus + " -> " + newStatus + "): " + saved.getTitle(),
				saved.getResolutionNotes(),
				LocalDateTime.now()
			);
		}

		// Restore machine to WORKING when no open breakdowns or active tasks remain
		if ((newStatus == BreakdownStatus.RESOLVED || newStatus == BreakdownStatus.CLOSED)
				&& machine.getStatus() != MachineStatus.INACTIVE) {
			boolean hasOpenBreakdowns = breakdownRepository.existsByMachineIdAndStatusIn(machine.getId(), OPEN_BREAKDOWN_STATUSES);
			boolean hasActiveTasks = taskRepository.existsByMachineIdAndStatusIn(machine.getId(), ACTIVE_TASK_STATUSES);
			if (!hasOpenBreakdowns && !hasActiveTasks) {
				machine.setStatus(MachineStatus.WORKING);
				machineRepository.save(machine);
			}
		}

		return BreakdownResponse.from(saved);
	}

	@Override
	@Transactional(readOnly = true)
	public List<BreakdownResponse> getMachineBreakdowns(Long machineId) {
		return breakdownRepository.findByMachineIdOrderByReportedAtDesc(machineId)
			.stream()
			.map(BreakdownResponse::from)
			.toList();
	}

	private Breakdown findDetailedOrThrow(Long id) {
		return breakdownRepository.findDetailedById(id)
			.orElseThrow(() -> new ResourceNotFoundException("Breakdown not found with id: " + id));
	}

	private String blankToNull(String val) {
		if (val == null) {
			return null;
		}
		String t = val.trim();
		return t.isEmpty() ? null : t;
	}
}
