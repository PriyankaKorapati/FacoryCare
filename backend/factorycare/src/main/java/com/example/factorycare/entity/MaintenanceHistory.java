package com.example.factorycare.entity;

import java.time.LocalDateTime;

import com.example.factorycare.enums.HistoryEventType;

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
import jakarta.persistence.Table;

@Entity
@Table(
	name = "maintenance_history",
	indexes = {
		@Index(name = "idx_history_machine", columnList = "machine_id"),
		@Index(name = "idx_history_performed_at", columnList = "performed_at"),
		@Index(name = "idx_history_event_type", columnList = "event_type")
	}
)
public class MaintenanceHistory {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "machine_id", nullable = false)
	private Machine machine;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "performed_by_user_id")
	private User performedBy;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "technician_id")
	private Technician technician;

	@Enumerated(EnumType.STRING)
	@Column(name = "event_type", nullable = false, length = 40)
	private HistoryEventType eventType;

	@Column(name = "reference_type", length = 40)
	private String referenceType;

	@Column(name = "reference_id")
	private Long referenceId;

	@Column(nullable = false, length = 200)
	private String summary;

	@Column(length = 2000)
	private String notes;

	@Column(name = "performed_at", nullable = false)
	private LocalDateTime performedAt;

	public MaintenanceHistory() {
	}

	@PrePersist
	public void onCreate() {
		if (this.performedAt == null) {
			this.performedAt = LocalDateTime.now();
		}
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

	public User getPerformedBy() {
		return performedBy;
	}

	public void setPerformedBy(User performedBy) {
		this.performedBy = performedBy;
	}

	public Technician getTechnician() {
		return technician;
	}

	public void setTechnician(Technician technician) {
		this.technician = technician;
	}

	public HistoryEventType getEventType() {
		return eventType;
	}

	public void setEventType(HistoryEventType eventType) {
		this.eventType = eventType;
	}

	public String getReferenceType() {
		return referenceType;
	}

	public void setReferenceType(String referenceType) {
		this.referenceType = referenceType;
	}

	public Long getReferenceId() {
		return referenceId;
	}

	public void setReferenceId(Long referenceId) {
		this.referenceId = referenceId;
	}

	public String getSummary() {
		return summary;
	}

	public void setSummary(String summary) {
		this.summary = summary;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public LocalDateTime getPerformedAt() {
		return performedAt;
	}

	public void setPerformedAt(LocalDateTime performedAt) {
		this.performedAt = performedAt;
	}
}
