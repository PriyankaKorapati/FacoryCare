package com.example.factorycare.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.factorycare.dto.history.MaintenanceHistoryResponse;
import com.example.factorycare.service.MaintenanceHistoryService;

@RestController
@RequestMapping("/api/history")
public class MaintenanceHistoryController {

	private final MaintenanceHistoryService historyService;

	public MaintenanceHistoryController(MaintenanceHistoryService historyService) {
		this.historyService = historyService;
	}

	@GetMapping("/recent")
	@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
	public ResponseEntity<List<MaintenanceHistoryResponse>> getRecent() {
		return ResponseEntity.ok(historyService.getRecent());
	}

	@GetMapping("/machine/{machineId}")
	public ResponseEntity<List<MaintenanceHistoryResponse>> getByMachine(@PathVariable Long machineId) {
		return ResponseEntity.ok(historyService.getByMachine(machineId));
	}

	@GetMapping("/technician/{technicianId}")
	@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
	public ResponseEntity<List<MaintenanceHistoryResponse>> getByTechnician(@PathVariable Long technicianId) {
		return ResponseEntity.ok(historyService.getRecentByTechnician(technicianId));
	}
}
