package com.ems.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ems.dto.AttendanceResponse;
import com.ems.dto.DepartmentAttendanceSummary;
import com.ems.dto.MonthlyAttendanceReport;
import com.ems.entity.Attendance;
import com.ems.entity.Employee;
import com.ems.entity.UserAccount;
import com.ems.exception.BadRequestException;
import com.ems.exception.ConflictException;
import com.ems.exception.ResourceNotFoundException;
import com.ems.repository.AttendanceRepository;
import com.ems.repository.EmployeeRepository;
import com.ems.repository.UserRepository;

@Service
@Transactional
public class AttendanceService {

	private final AttendanceRepository attendanceRepository;
	private final EmployeeRepository employeeRepository;
	private final UserRepository userRepository;
	private final Clock clock;
	private final ZoneId attendanceZone;

	public AttendanceService(AttendanceRepository attendanceRepository, EmployeeRepository employeeRepository,
			UserRepository userRepository, Clock clock, ZoneId attendanceZone) {
		this.attendanceRepository = attendanceRepository;
		this.employeeRepository = employeeRepository;
		this.userRepository = userRepository;
		this.clock = clock;
		this.attendanceZone = attendanceZone;
	}

	public AttendanceResponse checkIn(String email) {
		Employee employee = findLinkedEmployee(email);
		if (!employee.isActive()) {
			throw new ConflictException("Inactive employees cannot check in.");
		}
		LocalDate today = today();
		if (attendanceRepository.findByEmployee_IdAndAttendanceDate(employee.getId(), today).isPresent()) {
			throw new ConflictException("Attendance has already been checked in for today.");
		}
		Attendance attendance = attendanceRepository.save(new Attendance(employee, today, Instant.now(clock)));
		return toResponse(attendance);
	}

	public AttendanceResponse checkOut(String email) {
		Employee employee = findLinkedEmployee(email);
		Attendance attendance = attendanceRepository.findByEmployee_IdAndAttendanceDate(employee.getId(), today())
				.orElseThrow(() -> new ConflictException("Check in before checking out."));
		if (attendance.getCheckOutAt() != null) {
			throw new ConflictException("Attendance has already been checked out for today.");
		}
		attendance.setCheckOutAt(Instant.now(clock));
		return toResponse(attendanceRepository.save(attendance));
	}

	@Transactional(readOnly = true)
	public Page<AttendanceResponse> getMyHistory(String email, Pageable pageable) {
		Employee employee = findLinkedEmployee(email);
		return attendanceRepository.findByEmployee_IdOrderByAttendanceDateDesc(employee.getId(), pageable)
				.map(this::toResponse);
	}

	@Transactional(readOnly = true)
	public Page<AttendanceResponse> getDailyRecords(LocalDate date, Pageable pageable) {
		return attendanceRepository.findByAttendanceDate(date, pageable).map(this::toResponse);
	}

	@Transactional(readOnly = true)
	public Page<AttendanceResponse> getEmployeeHistory(Long employeeId, Pageable pageable) {
		if (!employeeRepository.existsById(employeeId)) {
			throw new ResourceNotFoundException("Employee " + employeeId + " was not found.");
		}
		return attendanceRepository.findByEmployee_IdOrderByAttendanceDateDesc(employeeId, pageable)
				.map(this::toResponse);
	}

	@Transactional(readOnly = true)
	public MonthlyAttendanceReport getMyMonthlyReport(String email, int year, int month) {
		Employee employee = findLinkedEmployee(email);
		YearMonth period = toYearMonth(year, month);
		List<Attendance> records = attendanceRepository.findByEmployee_IdAndAttendanceDateBetweenOrderByAttendanceDateDesc(
				employee.getId(), period.atDay(1), period.atEndOfMonth());
		long completedDays = records.stream().filter(record -> record.getCheckOutAt() != null).count();
		long openShifts = records.size() - completedDays;
		List<DepartmentAttendanceSummary> departments = records.isEmpty() ? List.of()
				: List.of(new DepartmentAttendanceSummary(employee.getDepartment().getName(), records.size(), completedDays,
						openShifts));
		return new MonthlyAttendanceReport(year, month, records.size(), completedDays, openShifts, departments);
	}

	@Transactional(readOnly = true)
	public MonthlyAttendanceReport getMonthlyReport(int year, int month) {
		YearMonth period = toYearMonth(year, month);
		LocalDate startDate = period.atDay(1);
		LocalDate endDate = period.atEndOfMonth();
		List<DepartmentAttendanceSummary> departments = attendanceRepository
				.summarizeByDepartment(startDate, endDate).stream()
				.map(summary -> new DepartmentAttendanceSummary(summary.getDepartmentName(), summary.getAttendanceDays(),
						summary.getCompletedDays(), summary.getOpenShifts()))
				.toList();
		return new MonthlyAttendanceReport(year, month,
				attendanceRepository.countByAttendanceDateBetween(startDate, endDate),
				attendanceRepository.countByAttendanceDateBetweenAndCheckOutAtIsNotNull(startDate, endDate),
				attendanceRepository.countByAttendanceDateBetweenAndCheckOutAtIsNull(startDate, endDate), departments);
	}

	private Employee findLinkedEmployee(String email) {
		UserAccount user = userRepository.findByEmailIgnoreCase(email)
				.orElseThrow(() -> new AccessDeniedException("A registered employee account is required."));
		if (user.getEmployee() == null) {
			throw new AccessDeniedException("This account is not linked to an employee profile.");
		}
		return user.getEmployee();
	}

	private LocalDate today() {
		return LocalDate.now(clock.withZone(attendanceZone));
	}

	private YearMonth toYearMonth(int year, int month) {
		try {
			return YearMonth.of(year, month);
		} catch (java.time.DateTimeException exception) {
			throw new BadRequestException("Year and month must describe a valid calendar month.");
		}
	}

	private AttendanceResponse toResponse(Attendance attendance) {
		Employee employee = attendance.getEmployee();
		String status = attendance.getCheckOutAt() == null ? "CHECKED_IN" : "CHECKED_OUT";
		return new AttendanceResponse(attendance.getId(), employee.getId(),
				employee.getFirstName() + " " + employee.getLastName(), employee.getDepartment().getName(),
				attendance.getAttendanceDate(), attendance.getCheckInAt(), attendance.getCheckOutAt(), status);
	}
}