package com.example.factorycare.dto.auth;

import com.example.factorycare.dto.user.UserResponse;

public record AuthResponse(
	String token,
	String tokenType,
	long expiresInMs,
	UserResponse user
) {
}
