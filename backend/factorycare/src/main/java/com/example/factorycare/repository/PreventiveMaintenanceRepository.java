package com.example.factorycare.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.factorycare.entity.PreventiveMaintenance;
import com.example.factorycare.enums.MaintenanceFrequency;
import com.example.factorycare.enums.PreventiveStatus;

public interface PreventiveMaintenanceRepository extends JpaRepository<PreventiveMaintenance, Long> {

	boolean existsByMachineId(Long machineId);

	@EntityGraph(attributePaths = { "machine", "assignedTechnician" })
	@Query("""
		SELECT p FROM PreventiveMaintenance p
		WHERE (:status IS NULL OR p.status = :status)
		  AND (:frequency IS NULL OR p.frequency = :frequency)
		  AND (:machineId IS NULL OR p.machine.id = :machineId)
		  AND (:technicianId IS NULL OR p.assignedTechnician.id = :technicianId)
		  AND (:search IS NULL OR (
		      LOWER(p.title) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(p.description) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(p.machine.machineName) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(p.machine.machineCode) LIKE LOWER(CONCAT('%', :search, '%'))
		  ))
		""")
	Page<PreventiveMaintenance> searchSchedules(
		@Param("search") String search,
		@Param("status") PreventiveStatus status,
		@Param("frequency") MaintenanceFrequency frequency,
		@Param("machineId") Long machineId,
		@Param("technicianId") Long technicianId,
		Pageable pageable
	);

	@EntityGraph(attributePaths = { "machine", "assignedTechnician" })
	@Query("SELECT p FROM PreventiveMaintenance p WHERE p.id = :id")
	Optional<PreventiveMaintenance> findDetailedById(@Param("id") Long id);

	@EntityGraph(attributePaths = { "machine", "assignedTechnician" })
	List<PreventiveMaintenance> findTop6ByNextMaintenanceDateGreaterThanEqualOrderByNextMaintenanceDateAsc(LocalDate date);

	@EntityGraph(attributePaths = { "machine", "assignedTechnician" })
	List<PreventiveMaintenance> findByNextMaintenanceDateBeforeAndStatusNotOrderByNextMaintenanceDateAsc(
		LocalDate date,
		PreventiveStatus status
	);

	long countByNextMaintenanceDateBetween(LocalDate start, LocalDate end);

	long countByNextMaintenanceDateBeforeAndStatusNot(LocalDate date, PreventiveStatus status);

	@EntityGraph(attributePaths = { "machine", "assignedTechnician" })
	List<PreventiveMaintenance> findAllByOrderByNextMaintenanceDateAsc();
}
