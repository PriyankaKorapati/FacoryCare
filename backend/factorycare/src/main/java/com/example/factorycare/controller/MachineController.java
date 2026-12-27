package com.example.factorycare.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.factorycare.dto.common.PagedResponse;
import com.example.factorycare.dto.machine.MachineFilterOptions;
import com.example.factorycare.dto.machine.MachineRequest;
import com.example.factorycare.dto.machine.MachineResponse;
import com.example.factorycare.enums.MachineStatus;
import com.example.factorycare.service.MachineService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/machines")
public class MachineController {

	private final MachineService machineService;

	public MachineController(MachineService machineService) {
		this.machineService = machineService;
	}

	@PostMapping
	@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
	public ResponseEntity<MachineResponse> createMachine(@Valid @RequestBody MachineRequest request) {
		MachineResponse created = machineService.createMachine(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(created);
	}

	@GetMapping
	public ResponseEntity<PagedResponse<MachineResponse>> getAllMachines(
			@RequestParam(required = false) String search,
			@RequestParam(required = false) MachineStatus status,
			@RequestParam(required = false) String category,
			@RequestParam(required = false) String location,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size,
			@RequestParam(defaultValue = "createdAt") String sortBy,
			@RequestParam(defaultValue = "desc") String sortDir) {
		PagedResponse<MachineResponse> response = machineService.getAllMachines(
			search, status, category, location, page, size, sortBy, sortDir
		);
		return ResponseEntity.ok(response);
	}

	@GetMapping("/filters")
	public ResponseEntity<MachineFilterOptions> getFilterOptions() {
		return ResponseEntity.ok(machineService.getFilterOptions());
	}

	@GetMapping("/{id}")
	public ResponseEntity<MachineResponse> getMachineById(@PathVariable Long id) {
		return ResponseEntity.ok(machineService.getMachineById(id));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
	public ResponseEntity<MachineResponse> updateMachine(
			@PathVariable Long id,
			@Valid @RequestBody MachineRequest request) {
		return ResponseEntity.ok(machineService.updateMachine(id, request));
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<Void> deleteMachine(@PathVariable Long id) {
		machineService.deleteMachine(id);
		return ResponseEntity.noContent().build();
	}
}
