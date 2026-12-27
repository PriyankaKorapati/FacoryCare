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
import com.example.factorycare.dto.history.MaintenanceHistoryResponse;
import com.example.factorycare.dto.task.MaintenanceTaskResponse;
import com.example.factorycare.dto.technician.TechnicianRequest;
import com.example.factorycare.dto.technician.TechnicianResponse;
import com.example.factorycare.enums.EmploymentStatus;
import com.example.factorycare.enums.TechnicianAvailability;
import com.example.factorycare.service.TechnicianService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/technicians")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
public class TechnicianController {

	private final TechnicianService technicianService;

	public TechnicianController(TechnicianService technicianService) {
		this.technicianService = technicianService;
	}

	@PostMapping
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<TechnicianResponse> createTechnician(
			@Valid @RequestBody TechnicianRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(technicianService.createTechnician(request));
	}

	@GetMapping
	public ResponseEntity<PagedResponse<TechnicianResponse>> getTechnicians(
			@RequestParam(required = false) String search,
			@RequestParam(required = false) TechnicianAvailability availability,
			@RequestParam(required = false) EmploymentStatus employmentStatus,
			@RequestParam(required = false) String specialization,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size) {
		return ResponseEntity.ok(
			technicianService.getTechnicians(search, availability, employmentStatus, specialization, page, size)
		);
	}

	@GetMapping("/active")
	public ResponseEntity<List<TechnicianResponse>> getActiveTechnicians() {
		return ResponseEntity.ok(technicianService.getActiveTechnicians());
	}

	@GetMapping("/specializations")
	public ResponseEntity<List<String>> getSpecializations() {
		return ResponseEntity.ok(technicianService.getSpecializations());
	}

	@GetMapping("/{id}")
	public ResponseEntity<TechnicianResponse> getTechnicianById(@PathVariable Long id) {
		return ResponseEntity.ok(technicianService.getTechnicianById(id));
	}

	@GetMapping("/{id}/tasks")
	public ResponseEntity<List<MaintenanceTaskResponse>> getTechnicianTasks(@PathVariable Long id) {
		return ResponseEntity.ok(technicianService.getTechnicianTasks(id));
	}

	@GetMapping("/{id}/history")
	public ResponseEntity<List<MaintenanceHistoryResponse>> getTechnicianHistory(@PathVariable Long id) {
		return ResponseEntity.ok(technicianService.getTechnicianHistory(id));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<TechnicianResponse> updateTechnician(
			@PathVariable Long id,
			@Valid @RequestBody TechnicianRequest request) {
		return ResponseEntity.ok(technicianService.updateTechnician(id, request));
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<Void> deleteTechnician(@PathVariable Long id) {
		technicianService.deleteTechnician(id);
		return ResponseEntity.noContent().build();
	}
}
