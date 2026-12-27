package com.example.factorycare.service.impl;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.factorycare.dto.common.PagedResponse;
import com.example.factorycare.dto.user.UserCreateRequest;
import com.example.factorycare.dto.user.UserResponse;
import com.example.factorycare.dto.user.UserUpdateRequest;
import com.example.factorycare.entity.Technician;
import com.example.factorycare.entity.User;
import com.example.factorycare.enums.EmploymentStatus;
import com.example.factorycare.enums.Role;
import com.example.factorycare.enums.TechnicianAvailability;
import com.example.factorycare.exception.BadRequestException;
import com.example.factorycare.exception.DuplicateResourceException;
import com.example.factorycare.exception.ResourceNotFoundException;
import com.example.factorycare.repository.TechnicianRepository;
import com.example.factorycare.repository.UserRepository;
import com.example.factorycare.security.CurrentUserProvider;
import com.example.factorycare.service.UserService;

@Service
public class UserServiceImpl implements UserService {

	private final UserRepository userRepository;
	private final TechnicianRepository technicianRepository;
	private final PasswordEncoder passwordEncoder;
	private final CurrentUserProvider currentUserProvider;

	public UserServiceImpl(
			UserRepository userRepository,
			TechnicianRepository technicianRepository,
			PasswordEncoder passwordEncoder,
			CurrentUserProvider currentUserProvider) {
		this.userRepository = userRepository;
		this.technicianRepository = technicianRepository;
		this.passwordEncoder = passwordEncoder;
		this.currentUserProvider = currentUserProvider;
	}

	@Override
	@Transactional(readOnly = true)
	public PagedResponse<UserResponse> getUsers(String search, Role role, Boolean active, int page, int size) {
		PageRequest pageable = PageRequest.of(
			Math.max(page, 0),
			Math.min(Math.max(size, 1), 100),
			Sort.by(Sort.Direction.DESC, "createdAt")
		);
		Page<UserResponse> mapped = userRepository
			.searchUsers(blankToNull(search), role, active, pageable)
			.map(this::toResponse);
		return PagedResponse.from(mapped);
	}

	@Override
	@Transactional(readOnly = true)
	public UserResponse getUserById(Long id) {
		return toResponse(findOrThrow(id));
	}

	@Override
	@Transactional
	public UserResponse createUser(UserCreateRequest request) {
		String email = request.email().trim().toLowerCase();
		if (userRepository.existsByEmailIgnoreCase(email)) {
			throw new DuplicateResourceException("A user with email '" + email + "' already exists.");
		}

		User user = new User();
		user.setFullName(request.fullName().trim());
		user.setEmail(email);
		user.setPassword(passwordEncoder.encode(request.password()));
		user.setRole(request.role());
		user.setDepartment(blankToNull(request.department()));
		user.setActive(request.active() == null || request.active());
		User saved = userRepository.save(user);

		if (saved.getRole() == Role.TECHNICIAN && !technicianRepository.existsByEmailIgnoreCase(email)) {
			Technician tech = new Technician();
			tech.setUser(saved);
			tech.setName(saved.getFullName());
			tech.setEmail(email);
			tech.setPhone(blankToNull(request.phone()));
			tech.setSpecialization(
				request.specialization() != null && !request.specialization().isBlank()
					? request.specialization().trim()
					: "General Maintenance"
			);
			tech.setExperienceYears(0);
			tech.setAvailability(TechnicianAvailability.AVAILABLE);
			tech.setEmploymentStatus(saved.isActive() ? EmploymentStatus.ACTIVE : EmploymentStatus.INACTIVE);
			technicianRepository.save(tech);
		}

		return toResponse(saved);
	}

	@Override
	@Transactional
	public UserResponse updateUser(Long id, UserUpdateRequest request) {
		User user = findOrThrow(id);
		Long currentUserId = currentUserProvider.getCurrentUserId();
		if (user.getId().equals(currentUserId)) {
			if (!request.active()) {
				throw new BadRequestException("You cannot deactivate your own account.");
			}
			if (request.role() != Role.ADMIN) {
				throw new BadRequestException("You cannot remove your own ADMIN role.");
			}
		}

		user.setFullName(request.fullName().trim());
		user.setRole(request.role());
		user.setDepartment(blankToNull(request.department()));
		user.setActive(request.active());
		User updated = userRepository.save(user);

		// Keep linked technician profile synchronized if present
		technicianRepository.findByUserId(updated.getId()).ifPresent(tech -> {
			tech.setName(updated.getFullName());
			tech.setEmploymentStatus(updated.isActive() ? EmploymentStatus.ACTIVE : EmploymentStatus.INACTIVE);
			technicianRepository.save(tech);
		});

		return toResponse(updated);
	}

	@Override
	@Transactional
	public void deleteUser(Long id) {
		if (id.equals(currentUserProvider.getCurrentUserId())) {
			throw new BadRequestException("You cannot delete your own account.");
		}
		User user = findOrThrow(id);
		technicianRepository.findByUserId(user.getId()).ifPresent(tech -> {
			tech.setUser(null);
			technicianRepository.save(tech);
		});
		userRepository.delete(user);
	}

	private User findOrThrow(Long id) {
		return userRepository.findById(id)
			.orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
	}

	private UserResponse toResponse(User user) {
		Long techId = technicianRepository.findByUserId(user.getId()).map(Technician::getId).orElse(null);
		return UserResponse.from(user, techId);
	}

	private String blankToNull(String val) {
		if (val == null) {
			return null;
		}
		String t = val.trim();
		return t.isEmpty() ? null : t;
	}
}
