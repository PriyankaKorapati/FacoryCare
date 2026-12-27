package com.example.factorycare.controller;

import java.util.List;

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
import com.example.factorycare.dto.preventive.PreventiveCompletionRequest;
import com.example.factorycare.dto.preventive.PreventiveMaintenanceRequest;
import com.example.factorycare.dto.preventive.PreventiveMaintenanceResponse;
import com.example.factorycare.enums.MaintenanceFrequency;
import com.example.factorycare.enums.PreventiveStatus;
import com.example.factorycare.service.PreventiveMaintenanceService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/preventive-maintenance")
public class PreventiveMaintenanceController {

	private final PreventiveMaintenanceService preventiveService;

	public PreventiveMaintenanceController(PreventiveMaintenanceService preventiveService) {
		this.preventiveService = preventiveService;
	}

	@PostMapping
	@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
	public ResponseEntity<PreventiveMaintenanceResponse> createSchedule(
			@Valid @RequestBody PreventiveMaintenanceRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(preventiveService.createSchedule(request));
	}

	@GetMapping
	public ResponseEntity<PagedResponse<PreventiveMaintenanceResponse>> getSchedules(
			@RequestParam(required = false) String search,
			@RequestParam(required = false) PreventiveStatus status,
			@RequestParam(required = false) MaintenanceFrequency frequency,
			@RequestParam(required = false) Long machineId,
			@RequestParam(required = false) Long technicianId,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size) {
		return ResponseEntity.ok(
			preventiveService.getSchedules(search, status, frequency, machineId, technicianId, page, size)
		);
	}

	@GetMapping("/upcoming")
	public ResponseEntity<List<PreventiveMaintenanceResponse>> getUpcoming() {
		return ResponseEntity.ok(preventiveService.getUpcoming());
	}

	@GetMapping("/overdue")
	public ResponseEntity<List<PreventiveMaintenanceResponse>> getOverdue() {
		return ResponseEntity.ok(preventiveService.getOverdue());
	}

	@GetMapping("/{id}")
	public ResponseEntity<PreventiveMaintenanceResponse> getById(@PathVariable Long id) {
		return ResponseEntity.ok(preventiveService.getById(id));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
	public ResponseEntity<PreventiveMaintenanceResponse> updateSchedule(
			@PathVariable Long id,
			@Valid @RequestBody PreventiveMaintenanceRequest request) {
		return ResponseEntity.ok(preventiveService.updateSchedule(id, request));
	}

	@PostMapping("/{id}/complete")
	@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'TECHNICIAN')")
	public ResponseEntity<PreventiveMaintenanceResponse> recordCompletion(
			@PathVariable Long id,
			@RequestBody(required = false) PreventiveCompletionRequest request) {
		return ResponseEntity.ok(preventiveService.recordCompletion(id, request));
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
	public ResponseEntity<Void> deleteSchedule(@PathVariable Long id) {
		preventiveService.deleteSchedule(id);
		return ResponseEntity.noContent().build();
	}
}
