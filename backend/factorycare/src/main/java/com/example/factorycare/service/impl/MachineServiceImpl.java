package com.example.factorycare.service.impl;

import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.factorycare.dto.common.PagedResponse;
import com.example.factorycare.dto.machine.MachineFilterOptions;
import com.example.factorycare.dto.machine.MachineRequest;
import com.example.factorycare.dto.machine.MachineResponse;
import com.example.factorycare.entity.Machine;
import com.example.factorycare.enums.MachineStatus;
import com.example.factorycare.exception.BadRequestException;
import com.example.factorycare.exception.DuplicateResourceException;
import com.example.factorycare.exception.ResourceNotFoundException;
import com.example.factorycare.repository.BreakdownRepository;
import com.example.factorycare.repository.MachineRepository;
import com.example.factorycare.repository.MaintenanceTaskRepository;
import com.example.factorycare.repository.PreventiveMaintenanceRepository;
import com.example.factorycare.service.MachineService;

@Service
public class MachineServiceImpl implements MachineService {

	private static final int MAX_PAGE_SIZE = 100;
	private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
		"id", "machineCode", "machineName", "category", "location", "status", "installationDate", "createdAt", "updatedAt"
	);

	private final MachineRepository machineRepository;
	private final BreakdownRepository breakdownRepository;
	private final MaintenanceTaskRepository taskRepository;
	private final PreventiveMaintenanceRepository pmRepository;

	public MachineServiceImpl(
			MachineRepository machineRepository,
			BreakdownRepository breakdownRepository,
			MaintenanceTaskRepository taskRepository,
			PreventiveMaintenanceRepository pmRepository) {
		this.machineRepository = machineRepository;
		this.breakdownRepository = breakdownRepository;
		this.taskRepository = taskRepository;
		this.pmRepository = pmRepository;
	}

	@Override
	@Transactional
	public MachineResponse createMachine(MachineRequest request) {
		String normalizedCode = normalizeCode(request.getMachineCode());
		if (machineRepository.existsByMachineCodeIgnoreCase(normalizedCode)) {
			throw new DuplicateResourceException("Machine with code '" + normalizedCode + "' already exists.");
		}

		Machine machine = new Machine();
		applyRequestToEntity(request, machine, normalizedCode);
		if (machine.getStatus() == null) {
			machine.setStatus(MachineStatus.WORKING);
		}

		Machine saved = machineRepository.save(machine);
		return MachineResponse.from(saved);
	}

	@Override
	@Transactional(readOnly = true)
	public PagedResponse<MachineResponse> getAllMachines(
			String search,
			MachineStatus status,
			String category,
			String location,
			int page,
			int size,
			String sortBy,
			String sortDir) {
		if (page < 0) {
			throw new BadRequestException("Page index must be 0 or greater.");
		}
		if (size < 1 || size > MAX_PAGE_SIZE) {
			throw new BadRequestException("Page size must be between 1 and " + MAX_PAGE_SIZE + ".");
		}

		String safeSortField = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "createdAt";
		Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
		Pageable pageable = PageRequest.of(page, size, Sort.by(direction, safeSortField));

		Page<MachineResponse> mappedPage = machineRepository
			.searchMachines(
				blankToNull(search),
				status,
				blankToNull(category),
				blankToNull(location),
				pageable
			)
			.map(MachineResponse::from);

		return PagedResponse.from(mappedPage);
	}

	@Override
	@Transactional(readOnly = true)
	public MachineResponse getMachineById(Long id) {
		Machine machine = findMachineOrThrow(id);
		return MachineResponse.from(machine);
	}

	@Override
	@Transactional
	public MachineResponse updateMachine(Long id, MachineRequest request) {
		Machine machine = findMachineOrThrow(id);
		String normalizedCode = normalizeCode(request.getMachineCode());

		if (machineRepository.existsByMachineCodeIgnoreCaseAndIdNot(normalizedCode, id)) {
			throw new DuplicateResourceException("Another machine already uses code '" + normalizedCode + "'.");
		}

		MachineStatus previousStatus = machine.getStatus();
		applyRequestToEntity(request, machine, normalizedCode);
		if (machine.getStatus() == null) {
			machine.setStatus(previousStatus);
		}

		Machine updated = machineRepository.save(machine);
		return MachineResponse.from(updated);
	}

	@Override
	@Transactional
	public void deleteMachine(Long id) {
		Machine machine = findMachineOrThrow(id);
		if (breakdownRepository.existsByMachineId(id)
				|| taskRepository.existsByMachineId(id)
				|| pmRepository.existsByMachineId(id)) {
			throw new BadRequestException(
				"Cannot delete machine with linked breakdowns, maintenance tasks, or preventive schedules. Set its status to INACTIVE instead."
			);
		}
		machineRepository.delete(machine);
	}

	@Override
	@Transactional(readOnly = true)
	public MachineFilterOptions getFilterOptions() {
		return new MachineFilterOptions(
			machineRepository.findDistinctCategories(),
			machineRepository.findDistinctLocations()
		);
	}

	private Machine findMachineOrThrow(Long id) {
		return machineRepository.findById(id)
			.orElseThrow(() -> new ResourceNotFoundException("Machine not found with id: " + id));
	}

	private void applyRequestToEntity(MachineRequest request, Machine machine, String normalizedCode) {
		machine.setMachineCode(normalizedCode);
		machine.setMachineName(request.getMachineName().trim());
		machine.setCategory(request.getCategory().trim());
		machine.setManufacturer(blankToNull(request.getManufacturer()));
		machine.setModelNumber(blankToNull(request.getModelNumber()));
		machine.setLocation(request.getLocation().trim());
		machine.setInstallationDate(request.getInstallationDate());
		if (request.getStatus() != null) {
			machine.setStatus(request.getStatus());
		}
		machine.setDescription(blankToNull(request.getDescription()));
	}

	private String normalizeCode(String code) {
		return code.trim().toUpperCase();
	}

	private String blankToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
