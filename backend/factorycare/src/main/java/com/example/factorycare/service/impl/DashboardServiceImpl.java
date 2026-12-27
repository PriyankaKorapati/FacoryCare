package com.example.factorycare.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.factorycare.dto.breakdown.BreakdownResponse;
import com.example.factorycare.dto.dashboard.AdminDashboardResponse;
import com.example.factorycare.dto.dashboard.ChartDataPoint;
import com.example.factorycare.dto.dashboard.ManagerDashboardResponse;
import com.example.factorycare.dto.dashboard.TechnicianDashboardResponse;
import com.example.factorycare.dto.dashboard.TechnicianWorkloadPoint;
import com.example.factorycare.dto.history.MaintenanceHistoryResponse;
import com.example.factorycare.dto.preventive.PreventiveMaintenanceResponse;
import com.example.factorycare.dto.task.MaintenanceTaskResponse;
import com.example.factorycare.entity.Breakdown;
import com.example.factorycare.entity.Technician;
import com.example.factorycare.entity.User;
import com.example.factorycare.enums.BreakdownStatus;
import com.example.factorycare.enums.EmploymentStatus;
import com.example.factorycare.enums.MachineStatus;
import com.example.factorycare.enums.PreventiveStatus;
import com.example.factorycare.enums.Severity;
import com.example.factorycare.enums.TaskStatus;
import com.example.factorycare.enums.TechnicianAvailability;
import com.example.factorycare.repository.BreakdownRepository;
import com.example.factorycare.repository.MachineRepository;
import com.example.factorycare.repository.MaintenanceTaskRepository;
import com.example.factorycare.repository.PreventiveMaintenanceRepository;
import com.example.factorycare.repository.TechnicianRepository;
import com.example.factorycare.security.CurrentUserProvider;
import com.example.factorycare.service.DashboardService;
import com.example.factorycare.service.MaintenanceHistoryService;

@Service
public class DashboardServiceImpl implements DashboardService {

	private static final List<BreakdownStatus> OPEN_BREAKDOWNS = List.of(
		BreakdownStatus.REPORTED, BreakdownStatus.ACKNOWLEDGED, BreakdownStatus.ASSIGNED, BreakdownStatus.IN_PROGRESS
	);
	private static final List<TaskStatus> ACTIVE_TASKS = List.of(
		TaskStatus.PENDING, TaskStatus.ASSIGNED, TaskStatus.IN_PROGRESS
	);

	private final MachineRepository machineRepository;
	private final BreakdownRepository breakdownRepository;
	private final TechnicianRepository technicianRepository;
	private final MaintenanceTaskRepository taskRepository;
	private final PreventiveMaintenanceRepository pmRepository;
	private final MaintenanceHistoryService historyService;
	private final CurrentUserProvider currentUserProvider;

	public DashboardServiceImpl(
			MachineRepository machineRepository,
			BreakdownRepository breakdownRepository,
			TechnicianRepository technicianRepository,
			MaintenanceTaskRepository taskRepository,
			PreventiveMaintenanceRepository pmRepository,
			MaintenanceHistoryService historyService,
			CurrentUserProvider currentUserProvider) {
		this.machineRepository = machineRepository;
		this.breakdownRepository = breakdownRepository;
		this.technicianRepository = technicianRepository;
		this.taskRepository = taskRepository;
		this.pmRepository = pmRepository;
		this.historyService = historyService;
		this.currentUserProvider = currentUserProvider;
	}

	@Override
	@Transactional(readOnly = true)
	public AdminDashboardResponse getAdminDashboard() {
		long totalMachines = machineRepository.count();
		long working = machineRepository.countByStatus(MachineStatus.WORKING);
		long breakdown = machineRepository.countByStatus(MachineStatus.BREAKDOWN);
		long underMaint = machineRepository.countByStatus(MachineStatus.UNDER_MAINTENANCE);
		long inactive = machineRepository.countByStatus(MachineStatus.INACTIVE);

		long totalTechs = technicianRepository.count();
		long availTechs = technicianRepository.countByAvailability(TechnicianAvailability.AVAILABLE);

		long pendingTasks = taskRepository.countByStatus(TaskStatus.PENDING) + taskRepository.countByStatus(TaskStatus.ASSIGNED);
		long inProgressTasks = taskRepository.countByStatus(TaskStatus.IN_PROGRESS);
		long completedTasks = taskRepository.countByStatus(TaskStatus.COMPLETED);

		long openBreakdowns = breakdownRepository.countByStatusIn(OPEN_BREAKDOWNS);
		long criticalBreakdowns = breakdownRepository.countBySeverityAndStatusIn(Severity.CRITICAL, OPEN_BREAKDOWNS);

		LocalDate today = LocalDate.now();
		long upcomingPm = pmRepository.countByNextMaintenanceDateBetween(today, today.plusDays(30));
		long overduePm = pmRepository.countByNextMaintenanceDateBeforeAndStatusNot(today, PreventiveStatus.COMPLETED);

		return new AdminDashboardResponse(
			totalMachines, working, breakdown, underMaint, inactive,
			totalTechs, availTechs,
			pendingTasks, inProgressTasks, completedTasks,
			openBreakdowns, criticalBreakdowns,
			upcomingPm, overduePm,
			buildMachineStatusChart(working, breakdown, underMaint, inactive),
			buildMonthlyBreakdownTrends(),
			buildTaskStatusChart(),
			buildTechnicianWorkload(),
			breakdownRepository.findTop6ByOrderByReportedAtDesc().stream().map(BreakdownResponse::from).toList(),
			breakdownRepository.findBySeverityInAndStatusInOrderByReportedAtDesc(
				List.of(Severity.CRITICAL, Severity.HIGH), OPEN_BREAKDOWNS
			).stream().limit(6).map(BreakdownResponse::from).toList(),
			pmRepository.findTop6ByNextMaintenanceDateGreaterThanEqualOrderByNextMaintenanceDateAsc(today)
				.stream().map(PreventiveMaintenanceResponse::from).toList(),
			historyService.getRecent()
		);
	}

	@Override
	@Transactional(readOnly = true)
	public ManagerDashboardResponse getManagerDashboard() {
		long totalMachines = machineRepository.count();
		long working = machineRepository.countByStatus(MachineStatus.WORKING);
		long breakdown = machineRepository.countByStatus(MachineStatus.BREAKDOWN);
		long underMaint = machineRepository.countByStatus(MachineStatus.UNDER_MAINTENANCE);
		long inactive = machineRepository.countByStatus(MachineStatus.INACTIVE);

		long pendingBreakdowns = breakdownRepository.countByStatusIn(OPEN_BREAKDOWNS);
		long assignedTasks = taskRepository.countByStatus(TaskStatus.ASSIGNED);
		long inProgressTasks = taskRepository.countByStatus(TaskStatus.IN_PROGRESS);
		long availTechs = technicianRepository.countByAvailability(TechnicianAvailability.AVAILABLE);

		LocalDate today = LocalDate.now();
		long upcomingPm = pmRepository.countByNextMaintenanceDateBetween(today, today.plusDays(30));
		long overduePm = pmRepository.countByNextMaintenanceDateBeforeAndStatusNot(today, PreventiveStatus.COMPLETED);

		return new ManagerDashboardResponse(
			totalMachines,
			breakdown + underMaint,
			pendingBreakdowns,
			assignedTasks,
			inProgressTasks,
			availTechs,
			upcomingPm,
			overduePm,
			buildMachineStatusChart(working, breakdown, underMaint, inactive),
			buildMonthlyBreakdownTrends(),
			buildTaskStatusChart(),
			buildTechnicianWorkload(),
			breakdownRepository.findTop6ByOrderByReportedAtDesc().stream().map(BreakdownResponse::from).toList(),
			breakdownRepository.findBySeverityInAndStatusInOrderByReportedAtDesc(
				List.of(Severity.CRITICAL, Severity.HIGH), OPEN_BREAKDOWNS
			).stream().limit(6).map(BreakdownResponse::from).toList(),
			pmRepository.findTop6ByNextMaintenanceDateGreaterThanEqualOrderByNextMaintenanceDateAsc(today)
				.stream().map(PreventiveMaintenanceResponse::from).toList(),
			historyService.getRecent()
		);
	}

	@Override
	@Transactional(readOnly = true)
	public TechnicianDashboardResponse getTechnicianDashboard() {
		User current = currentUserProvider.getCurrentUser();
		Technician tech = technicianRepository.findByUserId(current.getId()).orElse(null);

		if (tech == null) {
			return new TechnicianDashboardResponse(
				null, current.getFullName(),
				0, 0, 0, 0,
				List.of(), List.of(), List.of()
			);
		}

		long pending = taskRepository.countByAssignedTechnicianIdAndStatus(tech.getId(), TaskStatus.PENDING)
			+ taskRepository.countByAssignedTechnicianIdAndStatus(tech.getId(), TaskStatus.ASSIGNED);
		long inProgress = taskRepository.countByAssignedTechnicianIdAndStatus(tech.getId(), TaskStatus.IN_PROGRESS);
		long completed = taskRepository.countByAssignedTechnicianIdAndStatus(tech.getId(), TaskStatus.COMPLETED);
		long total = pending + inProgress + completed;

		List<ChartDataPoint> statusChart = List.of(
			new ChartDataPoint("Assigned", pending),
			new ChartDataPoint("In Progress", inProgress),
			new ChartDataPoint("Completed", completed)
		);

		List<MaintenanceTaskResponse> upcoming = taskRepository
			.findByAssignedTechnicianIdAndStatusInOrderByDueDateAsc(tech.getId(), ACTIVE_TASKS)
			.stream()
			.limit(8)
			.map(MaintenanceTaskResponse::from)
			.toList();

		List<MaintenanceHistoryResponse> recentHistory = historyService.getRecentByTechnician(tech.getId());

		return new TechnicianDashboardResponse(
			tech.getId(),
			tech.getName(),
			total,
			pending,
			inProgress,
			completed,
			statusChart,
			upcoming,
			recentHistory
		);
	}

	private List<ChartDataPoint> buildMachineStatusChart(long working, long breakdown, long underMaint, long inactive) {
		return List.of(
			new ChartDataPoint("Working", working),
			new ChartDataPoint("Under Maintenance", underMaint),
			new ChartDataPoint("Breakdown", breakdown),
			new ChartDataPoint("Inactive", inactive)
		);
	}

	private List<ChartDataPoint> buildTaskStatusChart() {
		return List.of(
			new ChartDataPoint("Pending", taskRepository.countByStatus(TaskStatus.PENDING)),
			new ChartDataPoint("Assigned", taskRepository.countByStatus(TaskStatus.ASSIGNED)),
			new ChartDataPoint("In Progress", taskRepository.countByStatus(TaskStatus.IN_PROGRESS)),
			new ChartDataPoint("Completed", taskRepository.countByStatus(TaskStatus.COMPLETED)),
			new ChartDataPoint("Cancelled", taskRepository.countByStatus(TaskStatus.CANCELLED))
		);
	}

	private List<ChartDataPoint> buildMonthlyBreakdownTrends() {
		YearMonth now = YearMonth.now();
		Map<YearMonth, Long> counts = new LinkedHashMap<>();
		for (int i = 5; i >= 0; i--) {
			counts.put(now.minusMonths(i), 0L);
		}
		LocalDateTime start = now.minusMonths(5).atDay(1).atStartOfDay();
		List<Breakdown> recent = breakdownRepository.findByReportedAtGreaterThanEqualOrderByReportedAtAsc(start);
		for (Breakdown b : recent) {
			YearMonth ym = YearMonth.from(b.getReportedAt());
			if (counts.containsKey(ym)) {
				counts.put(ym, counts.get(ym) + 1);
			}
		}
		List<ChartDataPoint> result = new ArrayList<>();
		for (Map.Entry<YearMonth, Long> entry : counts.entrySet()) {
			String label = entry.getKey().getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
				+ " " + String.valueOf(entry.getKey().getYear()).substring(2);
			result.add(new ChartDataPoint(label, entry.getValue()));
		}
		return result;
	}

	private List<TechnicianWorkloadPoint> buildTechnicianWorkload() {
		return technicianRepository.findByEmploymentStatusOrderByNameAsc(EmploymentStatus.ACTIVE)
			.stream()
			.limit(8)
			.map(t -> new TechnicianWorkloadPoint(
				t.getId(),
				t.getName(),
				taskRepository.countByAssignedTechnicianIdAndStatusIn(t.getId(), ACTIVE_TASKS),
				taskRepository.countByAssignedTechnicianIdAndStatus(t.getId(), TaskStatus.COMPLETED)
			))
			.toList();
	}
}
