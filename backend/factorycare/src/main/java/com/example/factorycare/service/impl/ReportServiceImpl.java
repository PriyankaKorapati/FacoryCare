package com.example.factorycare.service.impl;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.factorycare.dto.breakdown.BreakdownResponse;
import com.example.factorycare.dto.dashboard.ChartDataPoint;
import com.example.factorycare.dto.history.MaintenanceHistoryResponse;
import com.example.factorycare.dto.machine.MachineResponse;
import com.example.factorycare.dto.preventive.PreventiveMaintenanceResponse;
import com.example.factorycare.dto.report.BreakdownReportResponse;
import com.example.factorycare.dto.report.MachineDowntimeRow;
import com.example.factorycare.dto.report.MachineReportResponse;
import com.example.factorycare.dto.report.MaintenanceTaskReportResponse;
import com.example.factorycare.dto.report.TechnicianPerformanceRow;
import com.example.factorycare.dto.task.MaintenanceTaskResponse;
import com.example.factorycare.entity.Breakdown;
import com.example.factorycare.entity.Machine;
import com.example.factorycare.entity.MaintenanceTask;
import com.example.factorycare.entity.Technician;
import com.example.factorycare.enums.BreakdownStatus;
import com.example.factorycare.enums.MachineStatus;
import com.example.factorycare.enums.Severity;
import com.example.factorycare.enums.TaskPriority;
import com.example.factorycare.enums.TaskStatus;
import com.example.factorycare.repository.BreakdownRepository;
import com.example.factorycare.repository.MachineRepository;
import com.example.factorycare.repository.MaintenanceHistoryRepository;
import com.example.factorycare.repository.MaintenanceTaskRepository;
import com.example.factorycare.repository.PreventiveMaintenanceRepository;
import com.example.factorycare.repository.TechnicianRepository;
import com.example.factorycare.service.ReportService;

@Service
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

	private final MachineRepository machineRepository;
	private final BreakdownRepository breakdownRepository;
	private final MaintenanceTaskRepository taskRepository;
	private final TechnicianRepository technicianRepository;
	private final PreventiveMaintenanceRepository pmRepository;
	private final MaintenanceHistoryRepository historyRepository;

	public ReportServiceImpl(
			MachineRepository machineRepository,
			BreakdownRepository breakdownRepository,
			MaintenanceTaskRepository taskRepository,
			TechnicianRepository technicianRepository,
			PreventiveMaintenanceRepository pmRepository,
			MaintenanceHistoryRepository historyRepository) {
		this.machineRepository = machineRepository;
		this.breakdownRepository = breakdownRepository;
		this.taskRepository = taskRepository;
		this.technicianRepository = technicianRepository;
		this.pmRepository = pmRepository;
		this.historyRepository = historyRepository;
	}

	@Override
	public MachineReportResponse getMachineReport(MachineStatus status, String category) {
		List<Machine> machines = machineRepository.findAll().stream()
			.filter(m -> status == null || m.getStatus() == status)
			.filter(m -> category == null || category.isBlank() || (m.getCategory() != null && m.getCategory().equalsIgnoreCase(category.trim())))
			.sorted(Comparator.comparing(Machine::getMachineCode))
			.toList();

		long working = machines.stream().filter(m -> m.getStatus() == MachineStatus.WORKING).count();
		long breakdown = machines.stream().filter(m -> m.getStatus() == MachineStatus.BREAKDOWN).count();
		long underMaint = machines.stream().filter(m -> m.getStatus() == MachineStatus.UNDER_MAINTENANCE).count();
		long inactive = machines.stream().filter(m -> m.getStatus() == MachineStatus.INACTIVE).count();

		Map<String, Long> categoryCounts = new LinkedHashMap<>();
		for (Machine m : machines) {
			String cat = m.getCategory() == null || m.getCategory().isBlank() ? "Uncategorized" : m.getCategory();
			categoryCounts.merge(cat, 1L, Long::sum);
		}

		List<ChartDataPoint> statusSummary = List.of(
			new ChartDataPoint("Working", working),
			new ChartDataPoint("Under Maintenance", underMaint),
			new ChartDataPoint("Breakdown", breakdown),
			new ChartDataPoint("Inactive", inactive)
		);
		List<ChartDataPoint> categorySummary = categoryCounts.entrySet().stream()
			.map(e -> new ChartDataPoint(e.getKey(), e.getValue()))
			.toList();

		return new MachineReportResponse(
			machines.size(),
			working,
			breakdown,
			underMaint,
			inactive,
			statusSummary,
			categorySummary,
			machines.stream().map(MachineResponse::from).toList()
		);
	}

	@Override
	public BreakdownReportResponse getBreakdownReport(
			LocalDate fromDate,
			LocalDate toDate,
			Long machineId,
			BreakdownStatus status,
			Severity severity) {
		LocalDateTime fromDt = fromDate != null ? fromDate.atStartOfDay() : null;
		LocalDateTime toDt = toDate != null ? toDate.atTime(LocalTime.MAX) : null;
		List<Breakdown> list = breakdownRepository.findForReport(fromDt, toDt, machineId, status, severity);

		long resolved = list.stream()
			.filter(b -> b.getStatus() == BreakdownStatus.RESOLVED || b.getStatus() == BreakdownStatus.CLOSED)
			.count();
		long open = list.size() - resolved;
		long critical = list.stream().filter(b -> b.getSeverity() == Severity.CRITICAL).count();

		double totalResolvedHours = 0;
		long resolvedWithTimestamp = 0;
		for (Breakdown b : list) {
			if (b.getReportedAt() != null && b.getResolvedAt() != null && !b.getResolvedAt().isBefore(b.getReportedAt())) {
				totalResolvedHours += Duration.between(b.getReportedAt(), b.getResolvedAt()).toMinutes() / 60.0;
				resolvedWithTimestamp++;
			}
		}
		double avgHours = resolvedWithTimestamp > 0 ? round2(totalResolvedHours / resolvedWithTimestamp) : 0.0;

		List<ChartDataPoint> sevSummary = new ArrayList<>();
		for (Severity s : Severity.values()) {
			long count = list.stream().filter(b -> b.getSeverity() == s).count();
			sevSummary.add(new ChartDataPoint(s.name(), count));
		}

		List<ChartDataPoint> statusSummary = new ArrayList<>();
		for (BreakdownStatus s : BreakdownStatus.values()) {
			long count = list.stream().filter(b -> b.getStatus() == s).count();
			statusSummary.add(new ChartDataPoint(s.name(), count));
		}

		return new BreakdownReportResponse(
			list.size(),
			open,
			resolved,
			critical,
			avgHours,
			sevSummary,
			statusSummary,
			list.stream().map(BreakdownResponse::from).toList()
		);
	}

	@Override
	public MaintenanceTaskReportResponse getMaintenanceTaskReport(
			LocalDate fromDate,
			LocalDate toDate,
			Long machineId,
			Long technicianId,
			TaskStatus status) {
		List<MaintenanceTask> list = taskRepository.findForReport(machineId, technicianId, status, fromDate, toDate);

		long pending = list.stream().filter(t -> t.getStatus() == TaskStatus.PENDING).count();
		long assigned = list.stream().filter(t -> t.getStatus() == TaskStatus.ASSIGNED).count();
		long inProgress = list.stream().filter(t -> t.getStatus() == TaskStatus.IN_PROGRESS).count();
		long completed = list.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
		long cancelled = list.stream().filter(t -> t.getStatus() == TaskStatus.CANCELLED).count();

		List<ChartDataPoint> prioritySummary = new ArrayList<>();
		for (TaskPriority p : TaskPriority.values()) {
			prioritySummary.add(new ChartDataPoint(p.name(), list.stream().filter(t -> t.getPriority() == p).count()));
		}

		List<ChartDataPoint> statusSummary = List.of(
			new ChartDataPoint("PENDING", pending),
			new ChartDataPoint("ASSIGNED", assigned),
			new ChartDataPoint("IN_PROGRESS", inProgress),
			new ChartDataPoint("COMPLETED", completed),
			new ChartDataPoint("CANCELLED", cancelled)
		);

		return new MaintenanceTaskReportResponse(
			list.size(),
			pending,
			assigned,
			inProgress,
			completed,
			cancelled,
			prioritySummary,
			statusSummary,
			list.stream().map(MaintenanceTaskResponse::from).toList()
		);
	}

	@Override
	public List<TechnicianPerformanceRow> getTechnicianPerformanceReport() {
		List<Technician> techs = technicianRepository.findAll().stream()
			.sorted(Comparator.comparing(Technician::getName))
			.toList();

		List<TechnicianPerformanceRow> rows = new ArrayList<>();
		for (Technician t : techs) {
			long assigned = taskRepository.countByAssignedTechnicianIdAndStatus(t.getId(), TaskStatus.ASSIGNED)
				+ taskRepository.countByAssignedTechnicianIdAndStatus(t.getId(), TaskStatus.PENDING);
			long inProgress = taskRepository.countByAssignedTechnicianIdAndStatus(t.getId(), TaskStatus.IN_PROGRESS);
			long completed = taskRepository.countByAssignedTechnicianIdAndStatus(t.getId(), TaskStatus.COMPLETED);
			long total = assigned + inProgress + completed;
			double rate = total > 0 ? round2((completed * 100.0) / total) : 0.0;
			rows.add(new TechnicianPerformanceRow(
				t.getId(),
				t.getName(),
				t.getSpecialization(),
				t.getAvailability(),
				t.getEmploymentStatus(),
				assigned,
				inProgress,
				completed,
				rate
			));
		}
		return rows;
	}

	@Override
	public List<PreventiveMaintenanceResponse> getPreventiveReport() {
		return pmRepository.findAllByOrderByNextMaintenanceDateAsc()
			.stream()
			.map(PreventiveMaintenanceResponse::from)
			.toList();
	}

	@Override
	public List<MachineDowntimeRow> getDowntimeReport(LocalDate fromDate, LocalDate toDate, Long machineId) {
		LocalDateTime fromDt = fromDate != null ? fromDate.atStartOfDay() : null;
		LocalDateTime toDt = toDate != null ? toDate.atTime(LocalTime.MAX) : null;
		List<Breakdown> breakdowns = breakdownRepository.findForReport(fromDt, toDt, machineId, null, null);
		List<Machine> machines = machineRepository.findAll().stream()
			.filter(m -> machineId == null || m.getId().equals(machineId))
			.sorted(Comparator.comparing(Machine::getMachineCode))
			.toList();

		Map<Long, List<Breakdown>> byMachine = new LinkedHashMap<>();
		for (Breakdown b : breakdowns) {
			byMachine.computeIfAbsent(b.getMachine().getId(), k -> new ArrayList<>()).add(b);
		}

		LocalDateTime now = LocalDateTime.now();
		List<MachineDowntimeRow> rows = new ArrayList<>();
		for (Machine m : machines) {
			List<Breakdown> mBreakdowns = byMachine.getOrDefault(m.getId(), List.of());
			long resolved = 0;
			long ongoing = 0;
			double totalHours = 0.0;

			for (Breakdown b : mBreakdowns) {
				LocalDateTime end;
				if (b.getResolvedAt() != null) {
					end = b.getResolvedAt();
					resolved++;
				} else {
					end = now;
					ongoing++;
				}
				if (b.getReportedAt() != null && !end.isBefore(b.getReportedAt())) {
					totalHours += Duration.between(b.getReportedAt(), end).toMinutes() / 60.0;
				}
			}

			double avgHours = mBreakdowns.isEmpty() ? 0.0 : round2(totalHours / mBreakdowns.size());
			rows.add(new MachineDowntimeRow(
				m.getId(),
				m.getMachineCode(),
				m.getMachineName(),
				m.getLocation(),
				mBreakdowns.size(),
				resolved,
				ongoing,
				round2(totalHours),
				avgHours
			));
		}
		return rows;
	}

	@Override
	public List<MaintenanceHistoryResponse> getHistoryReport(
			LocalDate fromDate,
			LocalDate toDate,
			Long machineId,
			Long technicianId) {
		LocalDateTime fromDt = fromDate != null ? fromDate.atStartOfDay() : null;
		LocalDateTime toDt = toDate != null ? toDate.atTime(LocalTime.MAX) : null;
		return historyRepository.findForReport(machineId, technicianId, fromDt, toDt)
			.stream()
			.map(MaintenanceHistoryResponse::from)
			.toList();
	}

	private double round2(double value) {
		return Math.round(value * 100.0) / 100.0;
	}
}
