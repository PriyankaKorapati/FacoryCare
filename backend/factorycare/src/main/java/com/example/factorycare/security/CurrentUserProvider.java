package com.example.factorycare.security;

import java.time.LocalDateTime;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.example.factorycare.entity.User;
import com.example.factorycare.exception.ResourceNotFoundException;
import com.example.factorycare.repository.UserRepository;

@Component
public class CurrentUserProvider {

	private final UserRepository userRepository;

	public CurrentUserProvider(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	public CustomUserDetails getCurrentUserDetails() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails details)) {
			throw new ResourceNotFoundException("Authenticated user not found in security context.");
		}
		return details;
	}

	public User getCurrentUser() {
		CustomUserDetails details = getCurrentUserDetails();
		return userRepository.findById(details.getId())
			.orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + details.getId()));
	}

	public Long getCurrentUserId() {
		return getCurrentUserDetails().getId();
	}

	public static String buildJsonError(int status, String error, String message, String path) {
		String safeMessage = message == null ? "" : message.replace("\"", "\\\"");
		String safePath = path == null ? "" : path.replace("\"", "\\\"");
		return "{"
			+ "\"timestamp\":\"" + LocalDateTime.now() + "\","
			+ "\"status\":" + status + ","
			+ "\"error\":\"" + error + "\","
			+ "\"message\":\"" + safeMessage + "\","
			+ "\"path\":\"" + safePath + "\""
			+ "}";
	}
}
