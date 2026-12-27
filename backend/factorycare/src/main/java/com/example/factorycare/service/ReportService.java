package com.example.factorycare.service;

import java.time.LocalDate;
import java.util.List;

import com.example.factorycare.dto.history.MaintenanceHistoryResponse;
import com.example.factorycare.dto.preventive.PreventiveMaintenanceResponse;
import com.example.factorycare.dto.report.BreakdownReportResponse;
import com.example.factorycare.dto.report.MachineDowntimeRow;
import com.example.factorycare.dto.report.MachineReportResponse;
import com.example.factorycare.dto.report.MaintenanceTaskReportResponse;
import com.example.factorycare.dto.report.TechnicianPerformanceRow;
import com.example.factorycare.enums.BreakdownStatus;
import com.example.factorycare.enums.MachineStatus;
import com.example.factorycare.enums.Severity;
import com.example.factorycare.enums.TaskStatus;

public interface ReportService {

	MachineReportResponse getMachineReport(MachineStatus status, String category);

	BreakdownReportResponse getBreakdownReport(LocalDate fromDate, LocalDate toDate, Long machineId, BreakdownStatus status, Severity severity);

	MaintenanceTaskReportResponse getMaintenanceTaskReport(LocalDate fromDate, LocalDate toDate, Long machineId, Long technicianId, TaskStatus status);

	List<TechnicianPerformanceRow> getTechnicianPerformanceReport();

	List<PreventiveMaintenanceResponse> getPreventiveReport();

	List<MachineDowntimeRow> getDowntimeReport(LocalDate fromDate, LocalDate toDate, Long machineId);

	List<MaintenanceHistoryResponse> getHistoryReport(LocalDate fromDate, LocalDate toDate, Long machineId, Long technicianId);
}
