package com.example.factorycare.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.factorycare.dto.breakdown.BreakdownCreateRequest;
import com.example.factorycare.dto.breakdown.BreakdownResponse;
import com.example.factorycare.dto.breakdown.BreakdownUpdateRequest;
import com.example.factorycare.dto.common.PagedResponse;
import com.example.factorycare.enums.BreakdownStatus;
import com.example.factorycare.enums.Severity;
import com.example.factorycare.service.BreakdownService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/breakdowns")
public class BreakdownController {

	private final BreakdownService breakdownService;

	public BreakdownController(BreakdownService breakdownService) {
		this.breakdownService = breakdownService;
	}

	@PostMapping
	@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'TECHNICIAN')")
	public ResponseEntity<BreakdownResponse> createBreakdown(
			@Valid @RequestBody BreakdownCreateRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(breakdownService.createBreakdown(request));
	}

	@GetMapping
	public ResponseEntity<PagedResponse<BreakdownResponse>> getBreakdowns(
			@RequestParam(required = false) String search,
			@RequestParam(required = false) BreakdownStatus status,
			@RequestParam(required = false) Severity severity,
			@RequestParam(required = false) Long machineId,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size) {
		return ResponseEntity.ok(
			breakdownService.getBreakdowns(search, status, severity, machineId, fromDate, toDate, page, size)
		);
	}

	@GetMapping("/machine/{machineId}")
	public ResponseEntity<List<BreakdownResponse>> getMachineBreakdowns(@PathVariable Long machineId) {
		return ResponseEntity.ok(breakdownService.getMachineBreakdowns(machineId));
	}

	@GetMapping("/{id}")
	public ResponseEntity<BreakdownResponse> getBreakdownById(@PathVariable Long id) {
		return ResponseEntity.ok(breakdownService.getBreakdownById(id));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'TECHNICIAN')")
	public ResponseEntity<BreakdownResponse> updateBreakdown(
			@PathVariable Long id,
			@Valid @RequestBody BreakdownUpdateRequest request) {
		return ResponseEntity.ok(breakdownService.updateBreakdown(id, request));
	}
}
