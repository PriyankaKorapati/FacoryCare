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
import com.example.factorycare.dto.task.MaintenanceTaskCreateRequest;
import com.example.factorycare.dto.task.MaintenanceTaskResponse;
import com.example.factorycare.dto.task.MaintenanceTaskUpdateRequest;
import com.example.factorycare.enums.TaskPriority;
import com.example.factorycare.enums.TaskStatus;
import com.example.factorycare.service.MaintenanceTaskService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/maintenance-tasks")
public class MaintenanceTaskController {

	private final MaintenanceTaskService taskService;

	public MaintenanceTaskController(MaintenanceTaskService taskService) {
		this.taskService = taskService;
	}

	@PostMapping
	@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
	public ResponseEntity<MaintenanceTaskResponse> createTask(
			@Valid @RequestBody MaintenanceTaskCreateRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(taskService.createTask(request));
	}

	@GetMapping
	public ResponseEntity<PagedResponse<MaintenanceTaskResponse>> getTasks(
			@RequestParam(required = false) String search,
			@RequestParam(required = false) TaskStatus status,
			@RequestParam(required = false) TaskPriority priority,
			@RequestParam(required = false) Long machineId,
			@RequestParam(required = false) Long technicianId,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size) {
		return ResponseEntity.ok(
			taskService.getTasks(search, status, priority, machineId, technicianId, page, size)
		);
	}

	@GetMapping("/{id}")
	public ResponseEntity<MaintenanceTaskResponse> getTaskById(@PathVariable Long id) {
		return ResponseEntity.ok(taskService.getTaskById(id));
	}

	@PutMapping("/{id}")
	public ResponseEntity<MaintenanceTaskResponse> updateTask(
			@PathVariable Long id,
			@Valid @RequestBody MaintenanceTaskUpdateRequest request) {
		return ResponseEntity.ok(taskService.updateTask(id, request));
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
	public ResponseEntity<Void> deleteTask(@PathVariable Long id) {
		taskService.deleteTask(id);
		return ResponseEntity.noContent().build();
	}
}
