package com.example.factorycare.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.factorycare.entity.MaintenanceTask;
import com.example.factorycare.enums.TaskPriority;
import com.example.factorycare.enums.TaskStatus;

public interface MaintenanceTaskRepository extends JpaRepository<MaintenanceTask, Long> {

	long countByStatus(TaskStatus status);

	long countByStatusIn(Collection<TaskStatus> statuses);

	long countByAssignedTechnicianIdAndStatus(Long technicianId, TaskStatus status);

	long countByAssignedTechnicianIdAndStatusIn(Long technicianId, Collection<TaskStatus> statuses);

	boolean existsByMachineIdAndStatusIn(Long machineId, Collection<TaskStatus> statuses);

	boolean existsByMachineId(Long machineId);

	boolean existsByAssignedTechnicianId(Long technicianId);

	@EntityGraph(attributePaths = { "machine", "breakdown", "assignedTechnician", "createdBy" })
	@Query("""
		SELECT t FROM MaintenanceTask t
		WHERE (:status IS NULL OR t.status = :status)
		  AND (:priority IS NULL OR t.priority = :priority)
		  AND (:machineId IS NULL OR t.machine.id = :machineId)
		  AND (:technicianId IS NULL OR t.assignedTechnician.id = :technicianId)
		  AND (:search IS NULL OR (
		      LOWER(t.taskTitle) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(COALESCE(t.description, '')) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(t.machine.machineName) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(t.machine.machineCode) LIKE LOWER(CONCAT('%', :search, '%'))
		  ))
		""")
	Page<MaintenanceTask> searchTasks(
		@Param("search") String search,
		@Param("status") TaskStatus status,
		@Param("priority") TaskPriority priority,
		@Param("machineId") Long machineId,
		@Param("technicianId") Long technicianId,
		Pageable pageable
	);

	@EntityGraph(attributePaths = { "machine", "breakdown", "assignedTechnician", "createdBy" })
	@Query("SELECT t FROM MaintenanceTask t WHERE t.id = :id")
	Optional<MaintenanceTask> findDetailedById(@Param("id") Long id);

	@EntityGraph(attributePaths = { "machine", "breakdown", "assignedTechnician", "createdBy" })
	List<MaintenanceTask> findByAssignedTechnicianIdOrderByDueDateAscCreatedAtDesc(Long technicianId);

	@EntityGraph(attributePaths = { "machine", "breakdown", "assignedTechnician", "createdBy" })
	List<MaintenanceTask> findByAssignedTechnicianIdAndStatusInOrderByDueDateAsc(
		Long technicianId,
		Collection<TaskStatus> statuses
	);

	@EntityGraph(attributePaths = { "machine", "breakdown", "assignedTechnician", "createdBy" })
	List<MaintenanceTask> findByBreakdownId(Long breakdownId);

	@EntityGraph(attributePaths = { "machine", "breakdown", "assignedTechnician", "createdBy" })
	@Query("""
		SELECT t FROM MaintenanceTask t
		WHERE (:machineId IS NULL OR t.machine.id = :machineId)
		  AND (:technicianId IS NULL OR t.assignedTechnician.id = :technicianId)
		  AND (:status IS NULL OR t.status = :status)
		  AND (:fromDate IS NULL OR t.dueDate >= :fromDate)
		  AND (:toDate IS NULL OR t.dueDate <= :toDate)
		ORDER BY t.createdAt DESC
		""")
	List<MaintenanceTask> findForReport(
		@Param("machineId") Long machineId,
		@Param("technicianId") Long technicianId,
		@Param("status") TaskStatus status,
		@Param("fromDate") LocalDate fromDate,
		@Param("toDate") LocalDate toDate
	);

	List<MaintenanceTask> findAll();
}
