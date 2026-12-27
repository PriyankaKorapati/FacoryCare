package com.example.factorycare.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.factorycare.dto.dashboard.AdminDashboardResponse;
import com.example.factorycare.dto.dashboard.ManagerDashboardResponse;
import com.example.factorycare.dto.dashboard.TechnicianDashboardResponse;
import com.example.factorycare.service.DashboardService;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

	private final DashboardService dashboardService;

	public DashboardController(DashboardService dashboardService) {
		this.dashboardService = dashboardService;
	}

	@GetMapping("/admin")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<AdminDashboardResponse> getAdminDashboard() {
		return ResponseEntity.ok(dashboardService.getAdminDashboard());
	}

	@GetMapping("/manager")
	@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
	public ResponseEntity<ManagerDashboardResponse> getManagerDashboard() {
		return ResponseEntity.ok(dashboardService.getManagerDashboard());
	}

	@GetMapping("/technician")
	@PreAuthorize("hasRole('TECHNICIAN')")
	public ResponseEntity<TechnicianDashboardResponse> getTechnicianDashboard() {
		return ResponseEntity.ok(dashboardService.getTechnicianDashboard());
	}
}
