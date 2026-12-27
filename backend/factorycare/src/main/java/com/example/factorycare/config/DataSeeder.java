package com.example.factorycare.config;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.example.factorycare.entity.Breakdown;
import com.example.factorycare.entity.Machine;
import com.example.factorycare.entity.MaintenanceHistory;
import com.example.factorycare.entity.MaintenanceTask;
import com.example.factorycare.entity.Notification;
import com.example.factorycare.entity.PreventiveMaintenance;
import com.example.factorycare.entity.Technician;
import com.example.factorycare.entity.User;
import com.example.factorycare.enums.BreakdownStatus;
import com.example.factorycare.enums.EmploymentStatus;
import com.example.factorycare.enums.HistoryEventType;
import com.example.factorycare.enums.MachineStatus;
import com.example.factorycare.enums.MaintenanceFrequency;
import com.example.factorycare.enums.NotificationType;
import com.example.factorycare.enums.PreventiveStatus;
import com.example.factorycare.enums.Role;
import com.example.factorycare.enums.Severity;
import com.example.factorycare.enums.TaskPriority;
import com.example.factorycare.enums.TaskStatus;
import com.example.factorycare.enums.TechnicianAvailability;
import com.example.factorycare.repository.BreakdownRepository;
import com.example.factorycare.repository.MachineRepository;
import com.example.factorycare.repository.MaintenanceHistoryRepository;
import com.example.factorycare.repository.MaintenanceTaskRepository;
import com.example.factorycare.repository.NotificationRepository;
import com.example.factorycare.repository.PreventiveMaintenanceRepository;
import com.example.factorycare.repository.TechnicianRepository;
import com.example.factorycare.repository.UserRepository;

/**
 * Seeds realistic demonstration records when app.seed.demo-data=true and the
 * database has no users yet. Never overwrites existing production records.
 */
@Component
@ConditionalOnProperty(name = "app.seed.demo-data", havingValue = "true")
public class DataSeeder implements CommandLineRunner {

	private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

	private final UserRepository userRepository;
	private final TechnicianRepository technicianRepository;
	private final MachineRepository machineRepository;
	private final BreakdownRepository breakdownRepository;
	private final MaintenanceTaskRepository taskRepository;
	private final PreventiveMaintenanceRepository pmRepository;
	private final MaintenanceHistoryRepository historyRepository;
	private final NotificationRepository notificationRepository;
	private final PasswordEncoder passwordEncoder;

	public DataSeeder(
			UserRepository userRepository,
			TechnicianRepository technicianRepository,
			MachineRepository machineRepository,
			BreakdownRepository breakdownRepository,
			MaintenanceTaskRepository taskRepository,
			PreventiveMaintenanceRepository pmRepository,
			MaintenanceHistoryRepository historyRepository,
			NotificationRepository notificationRepository,
			PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.technicianRepository = technicianRepository;
		this.machineRepository = machineRepository;
		this.breakdownRepository = breakdownRepository;
		this.taskRepository = taskRepository;
		this.pmRepository = pmRepository;
		this.historyRepository = historyRepository;
		this.notificationRepository = notificationRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	@Transactional
	public void run(String... args) {
		if (userRepository.count() > 0) {
			return;
		}

		log.info("Seeding FactoryCare demonstration data...");

		// Demo Users
		User admin = createUser("Arjun Mehta", "admin@factorycare.com", "Admin@123", Role.ADMIN, "Plant Administration");
		User manager = createUser("Priya Sharma", "manager@factorycare.com", "Manager@123", Role.MANAGER, "Maintenance Operations");
		User techUser1 = createUser("Ravi Kumar", "ravi.tech@factorycare.com", "Tech@123", Role.TECHNICIAN, "Hydraulics & CNC");
		User techUser2 = createUser("Ananya Verma", "ananya.tech@factorycare.com", "Tech@123", Role.TECHNICIAN, "Electrical & PLC");
		User techUser3 = createUser("Vikram Nair", "vikram.tech@factorycare.com", "Tech@123", Role.TECHNICIAN, "Mechanical Systems");

		// Demo Technician Profiles
		Technician tech1 = createTech(techUser1, "9876543210", "Hydraulics & CNC Systems", 7, TechnicianAvailability.BUSY);
		Technician tech2 = createTech(techUser2, "9876543211", "Electrical & Automation", 5, TechnicianAvailability.AVAILABLE);
		Technician tech3 = createTech(techUser3, "9876543212", "Mechanical & Conveyors", 6, TechnicianAvailability.AVAILABLE);

		// Demo Industrial Machines
		Machine cnc = createMachine("MC-101", "CNC Milling Machine", "Machining", "Haas Automation", "VF-2SS",
			"Bay A - Line 1", LocalDate.of(2022, 3, 15), MachineStatus.UNDER_MAINTENANCE,
			"High-speed 3-axis vertical CNC machining center for precision aluminum housings.");
		Machine press = createMachine("MC-102", "Hydraulic Press 250T", "Forming", "Schuler", "HP-250",
			"Bay A - Line 2", LocalDate.of(2020, 8, 20), MachineStatus.BREAKDOWN,
			"Heavy-duty 250-ton hydraulic stamping press for chassis bracket fabrication.");
		Machine conveyor = createMachine("MC-103", "Industrial Conveyor Belt", "Material Handling", "Siemens Logistics", "CB-4000",
			"Bay B - Packaging", LocalDate.of(2021, 5, 10), MachineStatus.WORKING,
			"Automated modular belt conveyor connecting assembly and final packaging stations.");
		Machine moulding = createMachine("MC-104", "Injection Moulding Machine", "Moulding", "Engel", "ENG-180",
			"Bay C - Plastics", LocalDate.of(2023, 1, 12), MachineStatus.WORKING,
			"180-ton servo-hydraulic thermoplastic injection moulding unit.");
		Machine compressor = createMachine("MC-105", "Rotary Air Compressor", "Utilities", "Atlas Copco", "GA-75",
			"Utility Room - North", LocalDate.of(2019, 11, 5), MachineStatus.WORKING,
			"75 kW rotary screw compressor supplying plant-wide pneumatic pressure.");
		Machine welder = createMachine("MC-106", "Robotic Welding Cell", "Welding", "KUKA", "KR-16 R1610",
			"Bay B - Line 3", LocalDate.of(2022, 9, 28), MachineStatus.WORKING,
			"6-axis MIG robotic welding arm for sub-frame joints.");
		Machine laser = createMachine("MC-107", "Fiber Laser Cutter", "Cutting", "Trumpf", "TruLaser 3030",
			"Bay A - Line 3", LocalDate.of(2023, 6, 18), MachineStatus.WORKING,
			"4 kW fiber laser cutting system for sheet metal panels.");
		Machine pump = createMachine("MC-108", "Cooling Tower Pump B", "Utilities", "Grundfos", "CR-64",
			"Utility Room - South", LocalDate.of(2018, 4, 2), MachineStatus.INACTIVE,
			"Standby secondary coolant circulation pump reserved for peak summer load.");

		LocalDateTime now = LocalDateTime.now();

		// Demo Breakdowns (spread over recent months for trend charts & downtime metrics)
		Breakdown b1 = createBreakdown(conveyor, techUser3, tech3, "Conveyor belt tracking drift",
			"Belt drifted 18mm toward the north guide rail during shift B packaging run.",
			Severity.MEDIUM, BreakdownStatus.RESOLVED, "Realigned tension rollers and recalibrated belt tracker.",
			now.minusMonths(4).minusDays(3), now.minusMonths(4).minusDays(3).plusHours(5));

		Breakdown b2 = createBreakdown(compressor, techUser2, tech2, "High discharge temperature alarm",
			"Compressor shut down after oil separator temperature reached 108C.",
			Severity.HIGH, BreakdownStatus.RESOLVED, "Replaced clogged oil separator cartridge and flushed cooler fins.",
			now.minusMonths(3).minusDays(6), now.minusMonths(3).minusDays(5).plusHours(2));

		Breakdown b3 = createBreakdown(moulding, techUser1, tech1, "Nozzle heater band fault",
			"Zone 2 barrel heater failed to reach target setpoint of 220C.",
			Severity.MEDIUM, BreakdownStatus.RESOLVED, "Replaced faulty ceramic heater band and verified thermocouple wiring.",
			now.minusMonths(2).minusDays(10), now.minusMonths(2).minusDays(10).plusHours(6));

		Breakdown b4 = createBreakdown(welder, techUser2, tech2, "Wire feed servo fault",
			"Welding torch wire feeder stalled intermittently on seam weld cycle.",
			Severity.LOW, BreakdownStatus.CLOSED, "Cleaned feed liner, replaced contact tip, calibrated drive torque.",
			now.minusMonths(1).minusDays(4), now.minusMonths(1).minusDays(4).plusHours(3));

		Breakdown b5 = createBreakdown(cnc, techUser1, tech1, "Spindle bearing vibration spike",
			"Abnormal vibration measured at 9.2 mm/s during 12,000 RPM roughing pass.",
			Severity.HIGH, BreakdownStatus.IN_PROGRESS, "Disassembling spindle cartridge to inspect front angular bearings.",
			now.minusDays(2), null);

		Breakdown b6 = createBreakdown(press, manager, null, "Main hydraulic pressure drop",
			"System pressure drops below 120 bar during downward stamping stroke.",
			Severity.CRITICAL, BreakdownStatus.REPORTED, null,
			now.minusHours(5), null);

		// Demo Maintenance Tasks
		createTask("Inspect hydraulic seal pack", "Replace worn piston seals on Press 250T main ram and pressure-test.",
			press, b6, null, manager, TaskPriority.CRITICAL, TaskStatus.PENDING,
			null, LocalDate.now(), LocalDate.now().plusDays(1), null);

		createTask("CNC spindle bearing replacement", "Replace angular contact bearings and perform laser runout check.",
			cnc, b5, tech1, manager, TaskPriority.HIGH, TaskStatus.IN_PROGRESS,
			"Spindle housing removed; replacement SKF bearings staged at Bay A.",
			LocalDate.now().minusDays(1), LocalDate.now().plusDays(1), null);

		createTask("Electrical cabinet thermography scan", "Inspect breaker busbars and contactors inside Bay B distribution panel.",
			welder, null, tech2, manager, TaskPriority.MEDIUM, TaskStatus.ASSIGNED,
			null, LocalDate.now(), LocalDate.now().plusDays(4), null);

		createTask("Conveyor belt tension verification", "Measure belt slack and verify emergency pull-cord switch response.",
			conveyor, null, tech3, manager, TaskPriority.LOW, TaskStatus.ASSIGNED,
			null, LocalDate.now(), LocalDate.now().plusDays(6), null);

		createTask("Oil separator cartridge replacement", "Completed replacement following high discharge temperature shutdown.",
			compressor, b2, tech2, manager, TaskPriority.HIGH, TaskStatus.COMPLETED,
			"Installed OEM cartridge, verified operating temperature steady at 84C.",
			LocalDate.now().minusMonths(3).minusDays(6), LocalDate.now().minusMonths(3).minusDays(5),
			now.minusMonths(3).minusDays(5).plusHours(2));

		createTask("Nozzle heater band swap", "Replaced Zone 2 ceramic heater band and ran 30-cycle thermal test.",
			moulding, b3, tech1, manager, TaskPriority.MEDIUM, TaskStatus.COMPLETED,
			"Stable temperature control within +/- 1C.",
			LocalDate.now().minusMonths(2).minusDays(10), LocalDate.now().minusMonths(2).minusDays(9),
			now.minusMonths(2).minusDays(10).plusHours(6));

		// Demo Preventive Maintenance Schedules
		createPm(conveyor, tech3, "Conveyor belt alignment & lubrication",
			"Check roller bearings, belt tracking, scraper blades, and grease pillow blocks.",
			MaintenanceFrequency.WEEKLY, LocalDate.now().minusDays(2), LocalDate.now().minusDays(9),
			"Minor tracking drift corrected last cycle.", PreventiveStatus.OVERDUE);

		createPm(compressor, tech2, "Air filter & oil level inspection",
			"Blow out intake filter element, inspect oil sight glass, drain condensate trap.",
			MaintenanceFrequency.MONTHLY, LocalDate.now().plusDays(5), LocalDate.now().minusDays(25),
			"Oil level nominal; filter clean.", PreventiveStatus.SCHEDULED);

		createPm(cnc, tech1, "CNC ballscrew & coolant calibration",
			"Verify X/Y/Z axis backlash, flush coolant sump, and test spindle chiller.",
			MaintenanceFrequency.QUARTERLY, LocalDate.now().plusDays(14), LocalDate.now().minusMonths(3).plusDays(14),
			"Axis repeatability within 0.004 mm.", PreventiveStatus.SCHEDULED);

		createPm(laser, tech2, "Optics cleaning & chiller service",
			"Inspect protective lens, calibrate beam alignment, and replace DI water cartridge.",
			MaintenanceFrequency.HALF_YEARLY, LocalDate.now().plusDays(28), LocalDate.now().minusMonths(6).plusDays(28),
			"Protective glass replaced.", PreventiveStatus.SCHEDULED);

		createPm(press, tech1, "Annual hydraulic safety relief audit",
			"Test relief valve lift pressures, light curtains, and emergency stop interlocks.",
			MaintenanceFrequency.YEARLY, LocalDate.now().plusDays(45), LocalDate.now().minusYears(1).plusDays(45),
			"Certified compliant for annual plant safety audit.", PreventiveStatus.SCHEDULED);

		// Demo Maintenance History Entries
		recordHistory(conveyor, techUser3, tech3, HistoryEventType.BREAKDOWN_RESOLVED, "BREAKDOWN", b1.getId(),
			"Breakdown resolved: " + b1.getTitle(), b1.getResolutionNotes(), b1.getResolvedAt());
		recordHistory(compressor, techUser2, tech2, HistoryEventType.BREAKDOWN_RESOLVED, "BREAKDOWN", b2.getId(),
			"Breakdown resolved: " + b2.getTitle(), b2.getResolutionNotes(), b2.getResolvedAt());
		recordHistory(moulding, techUser1, tech1, HistoryEventType.BREAKDOWN_RESOLVED, "BREAKDOWN", b3.getId(),
			"Breakdown resolved: " + b3.getTitle(), b3.getResolutionNotes(), b3.getResolvedAt());
		recordHistory(welder, techUser2, tech2, HistoryEventType.BREAKDOWN_RESOLVED, "BREAKDOWN", b4.getId(),
			"Breakdown resolved: " + b4.getTitle(), b4.getResolutionNotes(), b4.getResolvedAt());
		recordHistory(cnc, techUser1, tech1, HistoryEventType.BREAKDOWN_REPORTED, "BREAKDOWN", b5.getId(),
			"Breakdown reported (HIGH): " + b5.getTitle(), b5.getDescription(), b5.getReportedAt());
		recordHistory(press, manager, null, HistoryEventType.BREAKDOWN_REPORTED, "BREAKDOWN", b6.getId(),
			"Breakdown reported (CRITICAL): " + b6.getTitle(), b6.getDescription(), b6.getReportedAt());

		// Demo Notifications
		createNotification(admin, NotificationType.CRITICAL_BREAKDOWN,
			"CRITICAL Breakdown: Hydraulic Press 250T",
			"Main hydraulic pressure drop reported on MC-102. Immediate assignment required.",
			"BREAKDOWN", b6.getId());
		createNotification(admin, NotificationType.PREVENTIVE_OVERDUE,
			"Overdue PM: Industrial Conveyor Belt",
			"Weekly conveyor belt alignment & lubrication is overdue by 2 days.",
			"PREVENTIVE", null);
		createNotification(manager, NotificationType.CRITICAL_BREAKDOWN,
			"CRITICAL Breakdown: Hydraulic Press 250T",
			"MC-102 pressure fell below 120 bar during stamping cycle.",
			"BREAKDOWN", b6.getId());
		createNotification(manager, NotificationType.TASK_UPDATED,
			"Task In Progress: CNC spindle bearing replacement",
			"Ravi Kumar started spindle disassembly on MC-101.",
			"TASK", null);
		createNotification(techUser1, NotificationType.TASK_ASSIGNED,
			"Assigned Task: CNC spindle bearing replacement",
			"High priority maintenance task assigned on MC-101.",
			"TASK", null);
		createNotification(techUser2, NotificationType.TASK_ASSIGNED,
			"Assigned Task: Electrical cabinet thermography scan",
			"Medium priority maintenance task assigned on MC-106.",
			"TASK", null);

		log.info("FactoryCare demonstration data seeded successfully.");
	}

	private User createUser(String fullName, String email, String rawPassword, Role role, String department) {
		User user = new User();
		user.setFullName(fullName);
		user.setEmail(email);
		user.setPassword(passwordEncoder.encode(rawPassword));
		user.setRole(role);
		user.setDepartment(department);
		user.setActive(true);
		return userRepository.save(user);
	}

	private Technician createTech(User user, String phone, String specialization, int years, TechnicianAvailability avail) {
		Technician tech = new Technician();
		tech.setUser(user);
		tech.setName(user.getFullName());
		tech.setEmail(user.getEmail());
		tech.setPhone(phone);
		tech.setSpecialization(specialization);
		tech.setExperienceYears(years);
		tech.setAvailability(avail);
		tech.setEmploymentStatus(EmploymentStatus.ACTIVE);
		return technicianRepository.save(tech);
	}

	private Machine createMachine(
			String code, String name, String category, String manufacturer, String model,
			String location, LocalDate installDate, MachineStatus status, String description) {
		Machine m = new Machine();
		m.setMachineCode(code);
		m.setMachineName(name);
		m.setCategory(category);
		m.setManufacturer(manufacturer);
		m.setModelNumber(model);
		m.setLocation(location);
		m.setInstallationDate(installDate);
		m.setStatus(status);
		m.setDescription(description);
		return machineRepository.save(m);
	}

	private Breakdown createBreakdown(
			Machine machine, User reportedBy, Technician assigned, String title, String description,
			Severity severity, BreakdownStatus status, String notes,
			LocalDateTime reportedAt, LocalDateTime resolvedAt) {
		Breakdown b = new Breakdown();
		b.setMachine(machine);
		b.setReportedBy(reportedBy);
		b.setAssignedTechnician(assigned);
		b.setTitle(title);
		b.setDescription(description);
		b.setSeverity(severity);
		b.setStatus(status);
		b.setResolutionNotes(notes);
		b.setReportedAt(reportedAt);
		b.setResolvedAt(resolvedAt);
		return breakdownRepository.save(b);
	}

	private void createTask(
			String title, String description, Machine machine, Breakdown breakdown,
			Technician tech, User createdBy, TaskPriority priority, TaskStatus status,
			String notes, LocalDate startDate, LocalDate dueDate, LocalDateTime completedAt) {
		MaintenanceTask t = new MaintenanceTask();
		t.setTaskTitle(title);
		t.setDescription(description);
		t.setMachine(machine);
		t.setBreakdown(breakdown);
		t.setAssignedTechnician(tech);
		t.setCreatedBy(createdBy);
		t.setPriority(priority);
		t.setStatus(status);
		t.setMaintenanceNotes(notes);
		t.setStartDate(startDate);
		t.setDueDate(dueDate);
		t.setCompletionDate(completedAt);
		taskRepository.save(t);
	}

	private void createPm(
			Machine machine, Technician tech, String title, String description,
			MaintenanceFrequency frequency, LocalDate nextDate, LocalDate lastCompleted,
			String notes, PreventiveStatus status) {
		PreventiveMaintenance pm = new PreventiveMaintenance();
		pm.setMachine(machine);
		pm.setAssignedTechnician(tech);
		pm.setTitle(title);
		pm.setDescription(description);
		pm.setFrequency(frequency);
		pm.setNextMaintenanceDate(nextDate);
		pm.setLastCompletedDate(lastCompleted);
		pm.setLastInspectionNotes(notes);
		pm.setStatus(status);
		pmRepository.save(pm);
	}

	private void recordHistory(
			Machine machine, User performedBy, Technician tech, HistoryEventType type,
			String refType, Long refId, String summary, String notes, LocalDateTime performedAt) {
		MaintenanceHistory h = new MaintenanceHistory();
		h.setMachine(machine);
		h.setPerformedBy(performedBy);
		h.setTechnician(tech);
		h.setEventType(type);
		h.setReferenceType(refType);
		h.setReferenceId(refId);
		h.setSummary(summary);
		h.setNotes(notes);
		h.setPerformedAt(performedAt);
		historyRepository.save(h);
	}

	private void createNotification(
			User recipient, NotificationType type, String title, String message,
			String refType, Long refId) {
		Notification n = new Notification();
		n.setRecipient(recipient);
		n.setType(type);
		n.setTitle(title);
		n.setMessage(message);
		n.setReferenceType(refType);
		n.setReferenceId(refId);
		n.setRead(false);
		notificationRepository.save(n);
	}
}
