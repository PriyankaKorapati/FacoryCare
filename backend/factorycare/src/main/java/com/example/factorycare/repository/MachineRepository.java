package com.example.factorycare.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.factorycare.entity.Machine;
import com.example.factorycare.enums.MachineStatus;

public interface MachineRepository extends JpaRepository<Machine, Long> {

	boolean existsByMachineCodeIgnoreCase(String machineCode);

	boolean existsByMachineCodeIgnoreCaseAndIdNot(String machineCode, Long id);

	long countByStatus(MachineStatus status);

	@Query("""
		SELECT m FROM Machine m
		WHERE (:status IS NULL OR m.status = :status)
		  AND (:category IS NULL OR LOWER(m.category) = LOWER(:category))
		  AND (:location IS NULL OR LOWER(m.location) = LOWER(:location))
		  AND (:search IS NULL OR (
		      LOWER(m.machineCode) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(m.machineName) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(COALESCE(m.manufacturer, '')) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(COALESCE(m.modelNumber, '')) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(COALESCE(m.location, '')) LIKE LOWER(CONCAT('%', :search, '%'))
		  ))
		""")
	Page<Machine> searchMachines(
		@Param("search") String search,
		@Param("status") MachineStatus status,
		@Param("category") String category,
		@Param("location") String location,
		Pageable pageable
	);

	@Query("SELECT DISTINCT m.category FROM Machine m WHERE m.category IS NOT NULL AND m.category <> '' ORDER BY m.category")
	List<String> findDistinctCategories();

	@Query("SELECT DISTINCT m.location FROM Machine m WHERE m.location IS NOT NULL AND m.location <> '' ORDER BY m.location")
	List<String> findDistinctLocations();
}
