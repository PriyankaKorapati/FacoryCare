package com.example.factorycare.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.example.factorycare.enums.MaintenanceFrequency;
import com.example.factorycare.enums.PreventiveStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(
	name = "preventive_maintenance",
	indexes = {
		@Index(name = "idx_pm_next_date", columnList = "next_maintenance_date"),
		@Index(name = "idx_pm_status", columnList = "status"),
		@Index(name = "idx_pm_machine", columnList = "machine_id")
	}
)
public class PreventiveMaintenance {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "machine_id", nullable = false)
	private Machine machine;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "assigned_technician_id")
	private Technician assignedTechnician;

	@Column(nullable = false, length = 180)
	private String title;

	@Column(nullable = false, length = 2000)
	private String description;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private MaintenanceFrequency frequency;

	@Column(name = "next_maintenance_date", nullable = false)
	private LocalDate nextMaintenanceDate;

	@Column(name = "last_completed_date")
	private LocalDate lastCompletedDate;

	@Column(name = "last_inspection_notes", length = 2000)
	private String lastInspectionNotes;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private PreventiveStatus status;

	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	public PreventiveMaintenance() {
	}

	@PrePersist
	public void onCreate() {
		LocalDateTime now = LocalDateTime.now();
		this.createdAt = now;
		this.updatedAt = now;
		if (this.status == null) {
			this.status = PreventiveStatus.SCHEDULED;
		}
	}

	@PreUpdate
	public void onUpdate() {
		this.updatedAt = LocalDateTime.now();
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Machine getMachine() {
		return machine;
	}

	public void setMachine(Machine machine) {
		this.machine = machine;
	}

	public Technician getAssignedTechnician() {
		return assignedTechnician;
	}

	public void setAssignedTechnician(Technician assignedTechnician) {
		this.assignedTechnician = assignedTechnician;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public MaintenanceFrequency getFrequency() {
		return frequency;
	}

	public void setFrequency(MaintenanceFrequency frequency) {
		this.frequency = frequency;
	}

	public LocalDate getNextMaintenanceDate() {
		return nextMaintenanceDate;
	}

	public void setNextMaintenanceDate(LocalDate nextMaintenanceDate) {
		this.nextMaintenanceDate = nextMaintenanceDate;
	}

	public LocalDate getLastCompletedDate() {
		return lastCompletedDate;
	}

	public void setLastCompletedDate(LocalDate lastCompletedDate) {
		this.lastCompletedDate = lastCompletedDate;
	}

	public String getLastInspectionNotes() {
		return lastInspectionNotes;
	}

	public void setLastInspectionNotes(String lastInspectionNotes) {
		this.lastInspectionNotes = lastInspectionNotes;
	}

	public PreventiveStatus getStatus() {
		return status;
	}

	public void setStatus(PreventiveStatus status) {
		this.status = status;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}
}
