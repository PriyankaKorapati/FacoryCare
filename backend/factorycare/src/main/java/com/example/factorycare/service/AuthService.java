package com.example.factorycare.service;

import com.example.factorycare.dto.auth.AuthResponse;
import com.example.factorycare.dto.auth.ChangePasswordRequest;
import com.example.factorycare.dto.auth.LoginRequest;
import com.example.factorycare.dto.auth.RegisterRequest;
import com.example.factorycare.dto.user.UserResponse;

public interface AuthService {

	AuthResponse register(RegisterRequest request);

	AuthResponse login(LoginRequest request);

	UserResponse getCurrentUser();

	void changePassword(ChangePasswordRequest request);
}
