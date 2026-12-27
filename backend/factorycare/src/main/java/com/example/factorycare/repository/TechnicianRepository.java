package com.example.factorycare.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.factorycare.entity.Technician;
import com.example.factorycare.enums.EmploymentStatus;
import com.example.factorycare.enums.TechnicianAvailability;

public interface TechnicianRepository extends JpaRepository<Technician, Long> {

	boolean existsByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

	Optional<Technician> findByUserId(Long userId);

	Optional<Technician> findByEmailIgnoreCase(String email);

	long countByAvailability(TechnicianAvailability availability);

	long countByEmploymentStatus(EmploymentStatus status);

	List<Technician> findByEmploymentStatusOrderByNameAsc(EmploymentStatus status);

	@Query("""
		SELECT t FROM Technician t
		WHERE (:availability IS NULL OR t.availability = :availability)
		  AND (:employmentStatus IS NULL OR t.employmentStatus = :employmentStatus)
		  AND (:specialization IS NULL OR LOWER(t.specialization) = LOWER(:specialization))
		  AND (:search IS NULL OR (
		      LOWER(t.name) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(t.email) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(t.specialization) LIKE LOWER(CONCAT('%', :search, '%'))
		  ))
		""")
	Page<Technician> searchTechnicians(
		@Param("search") String search,
		@Param("availability") TechnicianAvailability availability,
		@Param("employmentStatus") EmploymentStatus employmentStatus,
		@Param("specialization") String specialization,
		Pageable pageable
	);

	@Query("SELECT DISTINCT t.specialization FROM Technician t WHERE t.specialization IS NOT NULL AND t.specialization <> '' ORDER BY t.specialization")
	List<String> findDistinctSpecializations();
}
