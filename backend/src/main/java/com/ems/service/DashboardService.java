package com.ems.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ems.dto.DashboardResponse;
import com.ems.dto.DepartmentEmployeeCount;
import com.ems.dto.RecentEmployeeSummary;
import com.ems.entity.Employee;
import com.ems.repository.AttendanceRepository;
import com.ems.repository.DepartmentRepository;
import com.ems.repository.EmployeeRepository;

@Service
public class DashboardService {

	private final EmployeeRepository employeeRepository;
	private final DepartmentRepository departmentRepository;
	private final AttendanceRepository attendanceRepository;
	private final Clock clock;
	private final ZoneId attendanceZone;

	public DashboardService(EmployeeRepository employeeRepository, DepartmentRepository departmentRepository,
			AttendanceRepository attendanceRepository, Clock clock, ZoneId attendanceZone) {
		this.employeeRepository = employeeRepository;
		this.departmentRepository = departmentRepository;
		this.attendanceRepository = attendanceRepository;
		this.clock = clock;
		this.attendanceZone = attendanceZone;
	}

	@Transactional(readOnly = true)
	public DashboardResponse getDashboard() {
		LocalDate attendanceDate = LocalDate.now(clock.withZone(attendanceZone));
		long totalEmployees = employeeRepository.count();
		long activeEmployees = employeeRepository.countByActiveTrue();
		long checkInsToday = attendanceRepository.countByAttendanceDate(attendanceDate);
		long completedCheckoutsToday = attendanceRepository
				.countByAttendanceDateAndCheckOutAtIsNotNull(attendanceDate);
		long openShiftsToday = attendanceRepository.countByAttendanceDateAndCheckOutAtIsNull(attendanceDate);
		double attendanceRatePercent = activeEmployees == 0 ? 0.0
				: Math.round(checkInsToday * 10_000.0 / activeEmployees) / 100.0;

		List<DepartmentEmployeeCount> departments = departmentRepository.countEmployeesByDepartment().stream()
				.map(department -> new DepartmentEmployeeCount(department.getDepartmentId(),
						department.getDepartmentName(), department.getEmployeeCount()))
				.toList();
		List<RecentEmployeeSummary> recentEmployees = employeeRepository.findTop5ByOrderByCreatedAtDesc().stream()
				.map(this::toRecentEmployee)
				.toList();

		return new DashboardResponse(totalEmployees, activeEmployees, attendanceDate, checkInsToday,
				completedCheckoutsToday, openShiftsToday, attendanceRatePercent, departments, recentEmployees);
	}

	private RecentEmployeeSummary toRecentEmployee(Employee employee) {
		return new RecentEmployeeSummary(employee.getId(), employee.getFirstName(), employee.getLastName(),
				employee.getEmail(), employee.getDepartment().getName(), employee.getCreatedAt());
	}
}