package com.example.factorycare.service.impl;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.factorycare.dto.common.PagedResponse;
import com.example.factorycare.dto.history.MaintenanceHistoryResponse;
import com.example.factorycare.dto.task.MaintenanceTaskResponse;
import com.example.factorycare.dto.technician.TechnicianRequest;
import com.example.factorycare.dto.technician.TechnicianResponse;
import com.example.factorycare.entity.Technician;
import com.example.factorycare.entity.User;
import com.example.factorycare.enums.EmploymentStatus;
import com.example.factorycare.enums.TaskStatus;
import com.example.factorycare.enums.TechnicianAvailability;
import com.example.factorycare.exception.BadRequestException;
import com.example.factorycare.exception.DuplicateResourceException;
import com.example.factorycare.exception.ResourceNotFoundException;
import com.example.factorycare.repository.MaintenanceTaskRepository;
import com.example.factorycare.repository.TechnicianRepository;
import com.example.factorycare.repository.UserRepository;
import com.example.factorycare.service.MaintenanceHistoryService;
import com.example.factorycare.service.TechnicianService;

@Service
public class TechnicianServiceImpl implements TechnicianService {

	private static final List<TaskStatus> ACTIVE_STATUSES = List.of(
		TaskStatus.PENDING, TaskStatus.ASSIGNED, TaskStatus.IN_PROGRESS
	);

	private final TechnicianRepository technicianRepository;
	private final UserRepository userRepository;
	private final MaintenanceTaskRepository taskRepository;
	private final MaintenanceHistoryService historyService;

	public TechnicianServiceImpl(
			TechnicianRepository technicianRepository,
			UserRepository userRepository,
			MaintenanceTaskRepository taskRepository,
			MaintenanceHistoryService historyService) {
		this.technicianRepository = technicianRepository;
		this.userRepository = userRepository;
		this.taskRepository = taskRepository;
		this.historyService = historyService;
	}

	@Override
	@Transactional
	public TechnicianResponse createTechnician(TechnicianRequest request) {
		String email = request.email().trim().toLowerCase();
		if (technicianRepository.existsByEmailIgnoreCase(email)) {
			throw new DuplicateResourceException("Technician with email '" + email + "' already exists.");
		}

		Technician tech = new Technician();
		applyRequest(request, tech, email);
		Technician saved = technicianRepository.save(tech);
		return toResponse(saved);
	}

	@Override
	@Transactional(readOnly = true)
	public PagedResponse<TechnicianResponse> getTechnicians(
			String search,
			TechnicianAvailability availability,
			EmploymentStatus employmentStatus,
			String specialization,
			int page,
			int size) {
		PageRequest pageable = PageRequest.of(
			Math.max(page, 0),
			Math.min(Math.max(size, 1), 100),
			Sort.by(Sort.Direction.ASC, "name")
		);
		Page<TechnicianResponse> mapped = technicianRepository
			.searchTechnicians(blankToNull(search), availability, employmentStatus, blankToNull(specialization), pageable)
			.map(this::toResponse);
		return PagedResponse.from(mapped);
	}

	@Override
	@Transactional(readOnly = true)
	public List<TechnicianResponse> getActiveTechnicians() {
		return technicianRepository.findByEmploymentStatusOrderByNameAsc(EmploymentStatus.ACTIVE)
			.stream()
			.map(this::toResponse)
			.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public TechnicianResponse getTechnicianById(Long id) {
		return toResponse(findOrThrow(id));
	}

	@Override
	@Transactional
	public TechnicianResponse updateTechnician(Long id, TechnicianRequest request) {
		Technician tech = findOrThrow(id);
		String email = request.email().trim().toLowerCase();
		if (technicianRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
			throw new DuplicateResourceException("Another technician already uses email '" + email + "'.");
		}
		applyRequest(request, tech, email);
		return toResponse(technicianRepository.save(tech));
	}

	@Override
	@Transactional
	public void deleteTechnician(Long id) {
		Technician tech = findOrThrow(id);
		if (taskRepository.existsByAssignedTechnicianId(id)) {
			throw new BadRequestException("Cannot delete technician with assigned maintenance tasks. Mark them INACTIVE instead.");
		}
		technicianRepository.delete(tech);
	}

	@Override
	@Transactional(readOnly = true)
	public List<String> getSpecializations() {
		return technicianRepository.findDistinctSpecializations();
	}

	@Override
	@Transactional(readOnly = true)
	public List<MaintenanceTaskResponse> getTechnicianTasks(Long technicianId) {
		findOrThrow(technicianId);
		return taskRepository.findByAssignedTechnicianIdOrderByDueDateAscCreatedAtDesc(technicianId)
			.stream()
			.map(MaintenanceTaskResponse::from)
			.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<MaintenanceHistoryResponse> getTechnicianHistory(Long technicianId) {
		findOrThrow(technicianId);
		return historyService.getRecentByTechnician(technicianId);
	}

	private Technician findOrThrow(Long id) {
		return technicianRepository.findById(id)
			.orElseThrow(() -> new ResourceNotFoundException("Technician not found with id: " + id));
	}

	private void applyRequest(TechnicianRequest request, Technician tech, String email) {
		tech.setName(request.name().trim());
		tech.setEmail(email);
		tech.setPhone(blankToNull(request.phone()));
		tech.setSpecialization(request.specialization().trim());
		tech.setExperienceYears(request.experienceYears() != null ? request.experienceYears() : 0);
		if (request.availability() != null) {
			tech.setAvailability(request.availability());
		} else if (tech.getAvailability() == null) {
			tech.setAvailability(TechnicianAvailability.AVAILABLE);
		}
		if (request.employmentStatus() != null) {
			tech.setEmploymentStatus(request.employmentStatus());
		} else if (tech.getEmploymentStatus() == null) {
			tech.setEmploymentStatus(EmploymentStatus.ACTIVE);
		}
		if (request.userId() != null) {
			User user = userRepository.findById(request.userId())
				.orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + request.userId()));
			tech.setUser(user);
		}
	}

	private TechnicianResponse toResponse(Technician tech) {
		long active = taskRepository.countByAssignedTechnicianIdAndStatusIn(tech.getId(), ACTIVE_STATUSES);
		long completed = taskRepository.countByAssignedTechnicianIdAndStatus(tech.getId(), TaskStatus.COMPLETED);
		return TechnicianResponse.from(tech, active, completed);
	}

	private String blankToNull(String val) {
		if (val == null) {
			return null;
		}
		String t = val.trim();
		return t.isEmpty() ? null : t;
	}
}
