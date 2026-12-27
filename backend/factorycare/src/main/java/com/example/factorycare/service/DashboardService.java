package com.example.factorycare.service;

import com.example.factorycare.dto.dashboard.AdminDashboardResponse;
import com.example.factorycare.dto.dashboard.ManagerDashboardResponse;
import com.example.factorycare.dto.dashboard.TechnicianDashboardResponse;

public interface DashboardService {

	AdminDashboardResponse getAdminDashboard();

	ManagerDashboardResponse getManagerDashboard();

	TechnicianDashboardResponse getTechnicianDashboard();
}
