package com.example.factorycare.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.factorycare.entity.MaintenanceHistory;

public interface MaintenanceHistoryRepository extends JpaRepository<MaintenanceHistory, Long> {

	@EntityGraph(attributePaths = { "machine", "performedBy", "technician" })
	List<MaintenanceHistory> findByMachineIdOrderByPerformedAtDesc(Long machineId);

	@EntityGraph(attributePaths = { "machine", "performedBy", "technician" })
	List<MaintenanceHistory> findTop10ByOrderByPerformedAtDesc();

	@EntityGraph(attributePaths = { "machine", "performedBy", "technician" })
	List<MaintenanceHistory> findTop10ByTechnicianIdOrderByPerformedAtDesc(Long technicianId);

	@EntityGraph(attributePaths = { "machine", "performedBy", "technician" })
	@Query("""
		SELECT h FROM MaintenanceHistory h
		WHERE (:machineId IS NULL OR h.machine.id = :machineId)
		  AND (:technicianId IS NULL OR h.technician.id = :technicianId)
		  AND (:fromDate IS NULL OR h.performedAt >= :fromDate)
		  AND (:toDate IS NULL OR h.performedAt <= :toDate)
		ORDER BY h.performedAt DESC
		""")
	List<MaintenanceHistory> findForReport(
		@Param("machineId") Long machineId,
		@Param("technicianId") Long technicianId,
		@Param("fromDate") LocalDateTime fromDate,
		@Param("toDate") LocalDateTime toDate
	);

	@EntityGraph(attributePaths = { "machine", "performedBy", "technician" })
	Page<MaintenanceHistory> findAllByOrderByPerformedAtDesc(Pageable pageable);
}
