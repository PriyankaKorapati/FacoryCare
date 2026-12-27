package com.example.factorycare.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.factorycare.dto.auth.AuthResponse;
import com.example.factorycare.dto.auth.ChangePasswordRequest;
import com.example.factorycare.dto.auth.LoginRequest;
import com.example.factorycare.dto.auth.RegisterRequest;
import com.example.factorycare.dto.user.UserResponse;
import com.example.factorycare.entity.Technician;
import com.example.factorycare.entity.User;
import com.example.factorycare.enums.EmploymentStatus;
import com.example.factorycare.enums.Role;
import com.example.factorycare.enums.TechnicianAvailability;
import com.example.factorycare.exception.BadRequestException;
import com.example.factorycare.exception.DuplicateResourceException;
import com.example.factorycare.repository.TechnicianRepository;
import com.example.factorycare.repository.UserRepository;
import com.example.factorycare.security.CurrentUserProvider;
import com.example.factorycare.security.CustomUserDetails;
import com.example.factorycare.security.JwtService;
import com.example.factorycare.service.AuthService;

@Service
public class AuthServiceImpl implements AuthService {

	private final UserRepository userRepository;
	private final TechnicianRepository technicianRepository;
	private final PasswordEncoder passwordEncoder;
	private final AuthenticationManager authenticationManager;
	private final JwtService jwtService;
	private final CurrentUserProvider currentUserProvider;
	private final long expirationMs;

	public AuthServiceImpl(
			UserRepository userRepository,
			TechnicianRepository technicianRepository,
			PasswordEncoder passwordEncoder,
			AuthenticationManager authenticationManager,
			JwtService jwtService,
			CurrentUserProvider currentUserProvider,
			@Value("${app.jwt.expiration-ms}") long expirationMs) {
		this.userRepository = userRepository;
		this.technicianRepository = technicianRepository;
		this.passwordEncoder = passwordEncoder;
		this.authenticationManager = authenticationManager;
		this.jwtService = jwtService;
		this.currentUserProvider = currentUserProvider;
		this.expirationMs = expirationMs;
	}

	@Override
	@Transactional
	public AuthResponse register(RegisterRequest request) {
		String email = request.email().trim().toLowerCase();
		if (userRepository.existsByEmailIgnoreCase(email)) {
			throw new DuplicateResourceException("An account with email '" + email + "' already exists.");
		}

		// Public registration always creates a TECHNICIAN account for least-privilege security
		User user = new User();
		user.setFullName(request.fullName().trim());
		user.setEmail(email);
		user.setPassword(passwordEncoder.encode(request.password()));
		user.setRole(Role.TECHNICIAN);
		user.setDepartment(blankToNull(request.department()));
		user.setActive(true);
		User savedUser = userRepository.save(user);

		Long techId = null;
		if (!technicianRepository.existsByEmailIgnoreCase(email)) {
			Technician tech = new Technician();
			tech.setUser(savedUser);
			tech.setName(savedUser.getFullName());
			tech.setEmail(email);
			tech.setPhone(blankToNull(request.phone()));
			tech.setSpecialization(
				request.specialization() != null && !request.specialization().isBlank()
					? request.specialization().trim()
					: "General Maintenance"
			);
			tech.setExperienceYears(0);
			tech.setAvailability(TechnicianAvailability.AVAILABLE);
			tech.setEmploymentStatus(EmploymentStatus.ACTIVE);
			techId = technicianRepository.save(tech).getId();
		}

		CustomUserDetails userDetails = new CustomUserDetails(savedUser);
		String token = jwtService.generateToken(userDetails);
		return new AuthResponse(token, "Bearer", expirationMs, UserResponse.from(savedUser, techId));
	}

	@Override
	@Transactional(readOnly = true)
	public AuthResponse login(LoginRequest request) {
		String email = request.email().trim().toLowerCase();
		Authentication authentication = authenticationManager.authenticate(
			new UsernamePasswordAuthenticationToken(email, request.password())
		);

		CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
		User user = userRepository.findById(userDetails.getId()).orElseThrow();
		Long techId = technicianRepository.findByUserId(user.getId()).map(Technician::getId).orElse(null);

		String token = jwtService.generateToken(userDetails);
		return new AuthResponse(token, "Bearer", expirationMs, UserResponse.from(user, techId));
	}

	@Override
	@Transactional(readOnly = true)
	public UserResponse getCurrentUser() {
		User user = currentUserProvider.getCurrentUser();
		Long techId = technicianRepository.findByUserId(user.getId()).map(Technician::getId).orElse(null);
		return UserResponse.from(user, techId);
	}

	@Override
	@Transactional
	public void changePassword(ChangePasswordRequest request) {
		User user = currentUserProvider.getCurrentUser();
		if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
			throw new BadRequestException("Current password is incorrect.");
		}
		if (request.currentPassword().equals(request.newPassword())) {
			throw new BadRequestException("New password must be different from your current password.");
		}
		user.setPassword(passwordEncoder.encode(request.newPassword()));
		userRepository.save(user);
	}

	private String blankToNull(String val) {
		if (val == null) {
			return null;
		}
		String t = val.trim();
		return t.isEmpty() ? null : t;
	}
}
