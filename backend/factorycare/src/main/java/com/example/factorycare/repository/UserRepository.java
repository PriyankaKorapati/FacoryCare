package com.example.factorycare.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.factorycare.entity.User;
import com.example.factorycare.enums.Role;

public interface UserRepository extends JpaRepository<User, Long> {

	Optional<User> findByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

	List<User> findByRoleInAndActiveTrue(List<Role> roles);

	long countByRole(Role role);

	@Query("""
		SELECT u FROM User u
		WHERE (:role IS NULL OR u.role = :role)
		  AND (:active IS NULL OR u.active = :active)
		  AND (:search IS NULL OR (
		      LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(COALESCE(u.department, '')) LIKE LOWER(CONCAT('%', :search, '%'))
		  ))
		""")
	Page<User> searchUsers(
		@Param("search") String search,
		@Param("role") Role role,
		@Param("active") Boolean active,
		Pageable pageable
	);
}
