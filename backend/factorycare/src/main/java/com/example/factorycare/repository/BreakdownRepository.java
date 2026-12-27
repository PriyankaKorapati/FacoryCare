package com.example.factorycare.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.factorycare.entity.Breakdown;
import com.example.factorycare.enums.BreakdownStatus;
import com.example.factorycare.enums.Severity;

public interface BreakdownRepository extends JpaRepository<Breakdown, Long> {

	long countByStatusIn(Collection<BreakdownStatus> statuses);

	long countBySeverityAndStatusIn(Severity severity, Collection<BreakdownStatus> statuses);

	boolean existsByMachineIdAndStatusIn(Long machineId, Collection<BreakdownStatus> statuses);

	boolean existsByMachineId(Long machineId);

	@EntityGraph(attributePaths = { "machine", "reportedBy", "assignedTechnician" })
	@Query("""
		SELECT b FROM Breakdown b
		WHERE (:status IS NULL OR b.status = :status)
		  AND (:severity IS NULL OR b.severity = :severity)
		  AND (:machineId IS NULL OR b.machine.id = :machineId)
		  AND (:fromDate IS NULL OR b.reportedAt >= :fromDate)
		  AND (:toDate IS NULL OR b.reportedAt <= :toDate)
		  AND (:search IS NULL OR (
		      LOWER(b.title) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(b.description) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(b.machine.machineName) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(b.machine.machineCode) LIKE LOWER(CONCAT('%', :search, '%'))
		  ))
		""")
	Page<Breakdown> searchBreakdowns(
		@Param("search") String search,
		@Param("status") BreakdownStatus status,
		@Param("severity") Severity severity,
		@Param("machineId") Long machineId,
		@Param("fromDate") LocalDateTime fromDate,
		@Param("toDate") LocalDateTime toDate,
		Pageable pageable
	);

	@EntityGraph(attributePaths = { "machine", "reportedBy", "assignedTechnician" })
	@Query("SELECT b FROM Breakdown b WHERE b.id = :id")
	java.util.Optional<Breakdown> findDetailedById(@Param("id") Long id);

	@EntityGraph(attributePaths = { "machine", "reportedBy", "assignedTechnician" })
	List<Breakdown> findTop6ByOrderByReportedAtDesc();

	@EntityGraph(attributePaths = { "machine", "reportedBy", "assignedTechnician" })
	List<Breakdown> findBySeverityInAndStatusInOrderByReportedAtDesc(
		Collection<Severity> severities,
		Collection<BreakdownStatus> statuses
	);

	@EntityGraph(attributePaths = { "machine", "reportedBy", "assignedTechnician" })
	List<Breakdown> findByMachineIdOrderByReportedAtDesc(Long machineId);

	@EntityGraph(attributePaths = { "machine", "reportedBy", "assignedTechnician" })
	@Query("""
		SELECT b FROM Breakdown b
		WHERE (:fromDate IS NULL OR b.reportedAt >= :fromDate)
		  AND (:toDate IS NULL OR b.reportedAt <= :toDate)
		  AND (:machineId IS NULL OR b.machine.id = :machineId)
		  AND (:status IS NULL OR b.status = :status)
		  AND (:severity IS NULL OR b.severity = :severity)
		ORDER BY b.reportedAt DESC
		""")
	List<Breakdown> findForReport(
		@Param("fromDate") LocalDateTime fromDate,
		@Param("toDate") LocalDateTime toDate,
		@Param("machineId") Long machineId,
		@Param("status") BreakdownStatus status,
		@Param("severity") Severity severity
	);

	List<Breakdown> findByReportedAtGreaterThanEqualOrderByReportedAtAsc(LocalDateTime fromDate);
}
