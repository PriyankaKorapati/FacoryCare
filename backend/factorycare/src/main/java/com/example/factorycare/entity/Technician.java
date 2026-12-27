package com.example.factorycare.entity;

import java.time.LocalDateTime;

import com.example.factorycare.enums.EmploymentStatus;
import com.example.factorycare.enums.TechnicianAvailability;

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
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(
	name = "technicians",
	indexes = {
		@Index(name = "idx_technicians_availability", columnList = "availability"),
		@Index(name = "idx_technicians_employment_status", columnList = "employment_status"),
		@Index(name = "idx_technicians_specialization", columnList = "specialization")
	}
)
public class Technician {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id", unique = true)
	private User user;

	@Column(nullable = false, length = 120)
	private String name;

	@Column(nullable = false, unique = true, length = 150)
	private String email;

	@Column(length = 30)
	private String phone;

	@Column(nullable = false, length = 120)
	private String specialization;

	@Column(name = "experience_years")
	private Integer experienceYears = 0;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private TechnicianAvailability availability;

	@Enumerated(EnumType.STRING)
	@Column(name = "employment_status", nullable = false, length = 30)
	private EmploymentStatus employmentStatus;

	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	public Technician() {
	}

	@PrePersist
	public void onCreate() {
		LocalDateTime now = LocalDateTime.now();
		this.createdAt = now;
		this.updatedAt = now;
		if (this.availability == null) {
			this.availability = TechnicianAvailability.AVAILABLE;
		}
		if (this.employmentStatus == null) {
			this.employmentStatus = EmploymentStatus.ACTIVE;
		}
		if (this.experienceYears == null) {
			this.experienceYears = 0;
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

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}

	public String getSpecialization() {
		return specialization;
	}

	public void setSpecialization(String specialization) {
		this.specialization = specialization;
	}

	public Integer getExperienceYears() {
		return experienceYears;
	}

	public void setExperienceYears(Integer experienceYears) {
		this.experienceYears = experienceYears;
	}

	public TechnicianAvailability getAvailability() {
		return availability;
	}

	public void setAvailability(TechnicianAvailability availability) {
		this.availability = availability;
	}

	public EmploymentStatus getEmploymentStatus() {
		return employmentStatus;
	}

	public void setEmploymentStatus(EmploymentStatus employmentStatus) {
		this.employmentStatus = employmentStatus;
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
