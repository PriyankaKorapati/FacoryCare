package com.example.factorycare.service;

import com.example.factorycare.dto.common.PagedResponse;
import com.example.factorycare.dto.user.UserCreateRequest;
import com.example.factorycare.dto.user.UserResponse;
import com.example.factorycare.dto.user.UserUpdateRequest;
import com.example.factorycare.enums.Role;

public interface UserService {

	PagedResponse<UserResponse> getUsers(String search, Role role, Boolean active, int page, int size);

	UserResponse getUserById(Long id);

	UserResponse createUser(UserCreateRequest request);

	UserResponse updateUser(Long id, UserUpdateRequest request);

	void deleteUser(Long id);
}
