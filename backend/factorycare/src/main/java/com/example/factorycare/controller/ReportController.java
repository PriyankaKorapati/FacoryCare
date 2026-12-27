package com.example.factorycare.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.factorycare.dto.history.MaintenanceHistoryResponse;
import com.example.factorycare.dto.preventive.PreventiveMaintenanceResponse;
import com.example.factorycare.dto.report.BreakdownReportResponse;
import com.example.factorycare.dto.report.MachineDowntimeRow;
import com.example.factorycare.dto.report.MachineReportResponse;
import com.example.factorycare.dto.report.MaintenanceTaskReportResponse;
import com.example.factorycare.dto.report.TechnicianPerformanceRow;
import com.example.factorycare.enums.BreakdownStatus;
import com.example.factorycare.enums.MachineStatus;
import com.example.factorycare.enums.Severity;
import com.example.factorycare.enums.TaskStatus;
import com.example.factorycare.service.ReportService;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
public class ReportController {

	private final ReportService reportService;

	public ReportController(ReportService reportService) {
		this.reportService = reportService;
	}

	@GetMapping("/machines")
	public ResponseEntity<MachineReportResponse> getMachineReport(
			@RequestParam(required = false) MachineStatus status,
			@RequestParam(required = false) String category) {
		return ResponseEntity.ok(reportService.getMachineReport(status, category));
	}

	@GetMapping("/breakdowns")
	public ResponseEntity<BreakdownReportResponse> getBreakdownReport(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
			@RequestParam(required = false) Long machineId,
			@RequestParam(required = false) BreakdownStatus status,
			@RequestParam(required = false) Severity severity) {
		return ResponseEntity.ok(reportService.getBreakdownReport(fromDate, toDate, machineId, status, severity));
	}

	@GetMapping("/maintenance")
	public ResponseEntity<MaintenanceTaskReportResponse> getMaintenanceTaskReport(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
			@RequestParam(required = false) Long machineId,
			@RequestParam(required = false) Long technicianId,
			@RequestParam(required = false) TaskStatus status) {
		return ResponseEntity.ok(
			reportService.getMaintenanceTaskReport(fromDate, toDate, machineId, technicianId, status)
		);
	}

	@GetMapping("/technicians")
	public ResponseEntity<List<TechnicianPerformanceRow>> getTechnicianPerformanceReport() {
		return ResponseEntity.ok(reportService.getTechnicianPerformanceReport());
	}

	@GetMapping("/preventive")
	public ResponseEntity<List<PreventiveMaintenanceResponse>> getPreventiveReport() {
		return ResponseEntity.ok(reportService.getPreventiveReport());
	}

	@GetMapping("/downtime")
	public ResponseEntity<List<MachineDowntimeRow>> getDowntimeReport(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
			@RequestParam(required = false) Long machineId) {
		return ResponseEntity.ok(reportService.getDowntimeReport(fromDate, toDate, machineId));
	}

	@GetMapping("/history")
	public ResponseEntity<List<MaintenanceHistoryResponse>> getHistoryReport(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
			@RequestParam(required = false) Long machineId,
			@RequestParam(required = false) Long technicianId) {
		return ResponseEntity.ok(reportService.getHistoryReport(fromDate, toDate, machineId, technicianId));
	}
}
