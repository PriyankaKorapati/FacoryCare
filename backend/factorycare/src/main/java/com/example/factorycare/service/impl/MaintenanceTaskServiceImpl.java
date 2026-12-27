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
import com.example.factorycare.dto.task.MaintenanceTaskCreateRequest;
import com.example.factorycare.dto.task.MaintenanceTaskResponse;
import com.example.factorycare.dto.task.MaintenanceTaskUpdateRequest;
import com.example.factorycare.entity.Breakdown;
import com.example.factorycare.entity.Machine;
import com.example.factorycare.entity.MaintenanceTask;
import com.example.factorycare.entity.Technician;
import com.example.factorycare.entity.User;
import com.example.factorycare.enums.BreakdownStatus;
import com.example.factorycare.enums.HistoryEventType;
import com.example.factorycare.enums.MachineStatus;
import com.example.factorycare.enums.NotificationType;
import com.example.factorycare.enums.Role;
import com.example.factorycare.enums.TaskPriority;
import com.example.factorycare.enums.TaskStatus;
import com.example.factorycare.enums.TechnicianAvailability;
import com.example.factorycare.exception.BadRequestException;
import com.example.factorycare.exception.ForbiddenException;
import com.example.factorycare.exception.ResourceNotFoundException;
import com.example.factorycare.repository.BreakdownRepository;
import com.example.factorycare.repository.MachineRepository;
import com.example.factorycare.repository.MaintenanceTaskRepository;
import com.example.factorycare.repository.TechnicianRepository;
import com.example.factorycare.security.CurrentUserProvider;
import com.example.factorycare.service.MaintenanceHistoryService;
import com.example.factorycare.service.MaintenanceTaskService;
import com.example.factorycare.service.NotificationService;

@Service
public class MaintenanceTaskServiceImpl implements MaintenanceTaskService {

	private static final List<BreakdownStatus> OPEN_BREAKDOWN_STATUSES = List.of(
		BreakdownStatus.REPORTED,
		BreakdownStatus.ACKNOWLEDGED,
		BreakdownStatus.ASSIGNED,
		BreakdownStatus.IN_PROGRESS
	);
	private static final List<TaskStatus> ACTIVE_TASK_STATUSES = List.of(
		TaskStatus.PENDING, TaskStatus.ASSIGNED, TaskStatus.IN_PROGRESS
	);

	private final MaintenanceTaskRepository taskRepository;
	private final MachineRepository machineRepository;
	private final BreakdownRepository breakdownRepository;
	private final TechnicianRepository technicianRepository;
	private final CurrentUserProvider currentUserProvider;
	private final MaintenanceHistoryService historyService;
	private final NotificationService notificationService;

	public MaintenanceTaskServiceImpl(
			MaintenanceTaskRepository taskRepository,
			MachineRepository machineRepository,
			BreakdownRepository breakdownRepository,
			TechnicianRepository technicianRepository,
			CurrentUserProvider currentUserProvider,
			MaintenanceHistoryService historyService,
			NotificationService notificationService) {
		this.taskRepository = taskRepository;
		this.machineRepository = machineRepository;
		this.breakdownRepository = breakdownRepository;
		this.technicianRepository = technicianRepository;
		this.currentUserProvider = currentUserProvider;
		this.historyService = historyService;
		this.notificationService = notificationService;
	}

	@Override
	@Transactional
	public MaintenanceTaskResponse createTask(MaintenanceTaskCreateRequest request) {
		User creator = currentUserProvider.getCurrentUser();
		Machine machine = machineRepository.findById(request.machineId())
			.orElseThrow(() -> new ResourceNotFoundException("Machine not found with id: " + request.machineId()));

		Breakdown breakdown = null;
		if (request.breakdownId() != null) {
			breakdown = breakdownRepository.findDetailedById(request.breakdownId())
				.orElseThrow(() -> new ResourceNotFoundException("Breakdown not found with id: " + request.breakdownId()));
			if (!breakdown.getMachine().getId().equals(machine.getId())) {
				throw new BadRequestException("Selected breakdown does not belong to the chosen machine.");
			}
		}

		Technician technician = null;
		if (request.assignedTechnicianId() != null) {
			technician = technicianRepository.findById(request.assignedTechnicianId())
				.orElseThrow(() -> new ResourceNotFoundException("Technician not found with id: " + request.assignedTechnicianId()));
		}

		MaintenanceTask task = new MaintenanceTask();
		task.setTaskTitle(request.taskTitle().trim());
		task.setDescription(blankToNull(request.description()));
		task.setMachine(machine);
		task.setBreakdown(breakdown);
		task.setAssignedTechnician(technician);
		task.setCreatedBy(creator);
		task.setPriority(request.priority());
		task.setStartDate(request.startDate() != null ? request.startDate() : LocalDate.now());
		task.setDueDate(request.dueDate());
		task.setStatus(technician != null ? TaskStatus.ASSIGNED : TaskStatus.PENDING);

		MaintenanceTask saved = taskRepository.save(task);

		if (breakdown != null && breakdown.getStatus() != BreakdownStatus.RESOLVED && breakdown.getStatus() != BreakdownStatus.CLOSED) {
			if (technician != null) {
				breakdown.setAssignedTechnician(technician);
				breakdown.setStatus(BreakdownStatus.ASSIGNED);
			}
			breakdownRepository.save(breakdown);
		}

		if (machine.getStatus() != MachineStatus.INACTIVE) {
			machine.setStatus(MachineStatus.UNDER_MAINTENANCE);
			machineRepository.save(machine);
		}

		if (technician != null) {
			syncTechnicianAvailability(technician);
			if (technician.getUser() != null) {
				notificationService.notifyUser(
					technician.getUser(),
					NotificationType.TASK_ASSIGNED,
					"New Maintenance Task: " + saved.getTaskTitle(),
					"Assigned on " + machine.getMachineCode() + " (" + machine.getMachineName() + ") with priority " + saved.getPriority() + ".",
					"TASK",
					saved.getId()
				);
			}
		}

		historyService.record(
			machine,
			creator,
			technician,
			technician != null ? HistoryEventType.TASK_ASSIGNED : HistoryEventType.TASK_CREATED,
			"TASK",
			saved.getId(),
			"Task " + (technician != null ? "assigned to " + technician.getName() : "created") + ": " + saved.getTaskTitle(),
			saved.getDescription(),
			LocalDateTime.now()
		);

		return MaintenanceTaskResponse.from(saved);
	}

	@Override
	@Transactional(readOnly = true)
	public PagedResponse<MaintenanceTaskResponse> getTasks(
			String search,
			TaskStatus status,
			TaskPriority priority,
			Long machineId,
			Long technicianId,
			int page,
			int size) {
		User current = currentUserProvider.getCurrentUser();
		Long effectiveTechnicianId = technicianId;

		// Technicians only view tasks assigned to them
		if (current.getRole() == Role.TECHNICIAN) {
			Technician selfTech = technicianRepository.findByUserId(current.getId())
				.orElse(null);
			if (selfTech == null) {
				return new PagedResponse<>(List.of(), page, size, 0, 0, true, true);
			}
			effectiveTechnicianId = selfTech.getId();
		}

		PageRequest pageable = PageRequest.of(
			Math.max(page, 0),
			Math.min(Math.max(size, 1), 100),
			Sort.by(Sort.Direction.DESC, "createdAt")
		);

		Page<MaintenanceTaskResponse> mapped = taskRepository
			.searchTasks(blankToNull(search), status, priority, machineId, effectiveTechnicianId, pageable)
			.map(MaintenanceTaskResponse::from);
		return PagedResponse.from(mapped);
	}

	@Override
	@Transactional(readOnly = true)
	public MaintenanceTaskResponse getTaskById(Long id) {
		MaintenanceTask task = findDetailedOrThrow(id);
		User current = currentUserProvider.getCurrentUser();
		if (current.getRole() == Role.TECHNICIAN) {
			verifyTechnicianOwnership(current, task);
		}
		return MaintenanceTaskResponse.from(task);
	}

	@Override
	@Transactional
	public MaintenanceTaskResponse updateTask(Long id, MaintenanceTaskUpdateRequest request) {
		MaintenanceTask task = findDetailedOrThrow(id);
		User actor = currentUserProvider.getCurrentUser();
		TaskStatus previousStatus = task.getStatus();
		Technician previousTech = task.getAssignedTechnician();

		if (actor.getRole() == Role.TECHNICIAN) {
			verifyTechnicianOwnership(actor, task);
			// Technicians may only update status (to IN_PROGRESS/COMPLETED) and notes
			if (request.status() != null) {
				if (request.status() != TaskStatus.IN_PROGRESS && request.status() != TaskStatus.COMPLETED) {
					throw new ForbiddenException("Technicians can only set task status to IN_PROGRESS or COMPLETED.");
				}
				task.setStatus(request.status());
			}
			if (request.maintenanceNotes() != null) {
				task.setMaintenanceNotes(blankToNull(request.maintenanceNotes()));
			}
		} else {
			if (request.taskTitle() != null && !request.taskTitle().isBlank()) {
				task.setTaskTitle(request.taskTitle().trim());
			}
			if (request.description() != null) {
				task.setDescription(blankToNull(request.description()));
			}
			if (request.priority() != null) {
				task.setPriority(request.priority());
			}
			if (request.startDate() != null) {
				task.setStartDate(request.startDate());
			}
			if (request.dueDate() != null) {
				task.setDueDate(request.dueDate());
			}
			if (request.maintenanceNotes() != null) {
				task.setMaintenanceNotes(blankToNull(request.maintenanceNotes()));
			}
			if (request.assignedTechnicianId() != null) {
				Technician tech = technicianRepository.findById(request.assignedTechnicianId())
					.orElseThrow(() -> new ResourceNotFoundException("Technician not found with id: " + request.assignedTechnicianId()));
				task.setAssignedTechnician(tech);
				if (request.status() == null && previousStatus == TaskStatus.PENDING) {
					task.setStatus(TaskStatus.ASSIGNED);
				}
				if ((previousTech == null || !previousTech.getId().equals(tech.getId())) && tech.getUser() != null) {
					notificationService.notifyUser(
						tech.getUser(),
						NotificationType.TASK_ASSIGNED,
						"Maintenance Task Assigned: " + task.getTaskTitle(),
						"You have been assigned a task on " + task.getMachine().getMachineCode() + ".",
						"TASK",
						task.getId()
					);
				}
			}
			if (request.status() != null) {
				task.setStatus(request.status());
			}
		}

		TaskStatus newStatus = task.getStatus();
		Machine machine = task.getMachine();
		Breakdown breakdown = task.getBreakdown();

		if (newStatus == TaskStatus.IN_PROGRESS) {
			if (breakdown != null && breakdown.getStatus() != BreakdownStatus.RESOLVED && breakdown.getStatus() != BreakdownStatus.CLOSED) {
				breakdown.setStatus(BreakdownStatus.IN_PROGRESS);
				breakdownRepository.save(breakdown);
			}
			if (machine.getStatus() != MachineStatus.INACTIVE) {
				machine.setStatus(MachineStatus.UNDER_MAINTENANCE);
				machineRepository.save(machine);
			}
		}

		if (newStatus == TaskStatus.COMPLETED && previousStatus != TaskStatus.COMPLETED) {
			task.setCompletionDate(LocalDateTime.now());
			if (breakdown != null && breakdown.getStatus() != BreakdownStatus.RESOLVED && breakdown.getStatus() != BreakdownStatus.CLOSED) {
				breakdown.setStatus(BreakdownStatus.RESOLVED);
				breakdown.setResolvedAt(task.getCompletionDate());
				if (task.getMaintenanceNotes() != null) {
					breakdown.setResolutionNotes(task.getMaintenanceNotes());
				}
				breakdownRepository.save(breakdown);
			}
			historyService.record(
				machine,
				actor,
				task.getAssignedTechnician(),
				HistoryEventType.TASK_COMPLETED,
				"TASK",
				task.getId(),
				"Task completed: " + task.getTaskTitle(),
				task.getMaintenanceNotes(),
				task.getCompletionDate()
			);
			notificationService.notifyRoles(
				List.of(Role.ADMIN, Role.MANAGER),
				NotificationType.TASK_UPDATED,
				"Task Completed: " + task.getTaskTitle(),
				actor.getFullName() + " completed maintenance on " + machine.getMachineCode() + ".",
				"TASK",
				task.getId()
			);
		} else if (newStatus != previousStatus) {
			historyService.record(
				machine,
				actor,
				task.getAssignedTechnician(),
				HistoryEventType.TASK_STATUS_CHANGED,
				"TASK",
				task.getId(),
				"Task status changed (" + previousStatus + " -> " + newStatus + "): " + task.getTaskTitle(),
				task.getMaintenanceNotes(),
				LocalDateTime.now()
			);
			notificationService.notifyRoles(
				List.of(Role.ADMIN, Role.MANAGER),
				NotificationType.TASK_UPDATED,
				"Task Updated: " + task.getTaskTitle(),
				actor.getFullName() + " changed status to " + newStatus + ".",
				"TASK",
				task.getId()
			);
		}

		MaintenanceTask saved = taskRepository.save(task);

		if (previousTech != null) {
			syncTechnicianAvailability(previousTech);
		}
		if (saved.getAssignedTechnician() != null) {
			syncTechnicianAvailability(saved.getAssignedTechnician());
		}

		if ((newStatus == TaskStatus.COMPLETED || newStatus == TaskStatus.CANCELLED)
				&& machine.getStatus() != MachineStatus.INACTIVE) {
			boolean hasOpenBreakdowns = breakdownRepository.existsByMachineIdAndStatusIn(machine.getId(), OPEN_BREAKDOWN_STATUSES);
			boolean hasActiveTasks = taskRepository.existsByMachineIdAndStatusIn(machine.getId(), ACTIVE_TASK_STATUSES);
			if (!hasOpenBreakdowns && !hasActiveTasks) {
				machine.setStatus(MachineStatus.WORKING);
				machineRepository.save(machine);
			}
		}

		return MaintenanceTaskResponse.from(saved);
	}

	@Override
	@Transactional
	public void deleteTask(Long id) {
		MaintenanceTask task = findDetailedOrThrow(id);
		Technician tech = task.getAssignedTechnician();
		taskRepository.delete(task);
		if (tech != null) {
			syncTechnicianAvailability(tech);
		}
	}

	private MaintenanceTask findDetailedOrThrow(Long id) {
		return taskRepository.findDetailedById(id)
			.orElseThrow(() -> new ResourceNotFoundException("Maintenance task not found with id: " + id));
	}

	private void verifyTechnicianOwnership(User user, MaintenanceTask task) {
		Technician tech = technicianRepository.findByUserId(user.getId()).orElse(null);
		if (tech == null || task.getAssignedTechnician() == null
				|| !task.getAssignedTechnician().getId().equals(tech.getId())) {
			throw new ForbiddenException("You can only view or update maintenance tasks assigned to you.");
		}
	}

	private void syncTechnicianAvailability(Technician tech) {
		if (tech.getAvailability() == TechnicianAvailability.UNAVAILABLE) {
			return;
		}
		long inProgress = taskRepository.countByAssignedTechnicianIdAndStatus(tech.getId(), TaskStatus.IN_PROGRESS);
		tech.setAvailability(inProgress > 0 ? TechnicianAvailability.BUSY : TechnicianAvailability.AVAILABLE);
		technicianRepository.save(tech);
	}

	private String blankToNull(String val) {
		if (val == null) {
			return null;
		}
		String t = val.trim();
		return t.isEmpty() ? null : t;
	}
}
