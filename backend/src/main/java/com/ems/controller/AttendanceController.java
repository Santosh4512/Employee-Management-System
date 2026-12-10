package com.ems.controller;

import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ems.dto.AttendanceResponse;
import com.ems.dto.MonthlyAttendanceReport;
import com.ems.service.AttendanceService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

	private final AttendanceService attendanceService;

	public AttendanceController(AttendanceService attendanceService) {
		this.attendanceService = attendanceService;
	}

	@PostMapping("/check-in")
	public ResponseEntity<AttendanceResponse> checkIn(@AuthenticationPrincipal Jwt jwt) {
		return ResponseEntity.status(HttpStatus.CREATED).body(attendanceService.checkIn(jwt.getSubject()));
	}

	@PatchMapping("/check-out")
	public AttendanceResponse checkOut(@AuthenticationPrincipal Jwt jwt) {
		return attendanceService.checkOut(jwt.getSubject());
	}

	@GetMapping("/me")
	public Page<AttendanceResponse> getMyHistory(@AuthenticationPrincipal Jwt jwt,
			@PageableDefault(size = 20, sort = "attendanceDate", direction = Sort.Direction.DESC) Pageable pageable) {
		return attendanceService.getMyHistory(jwt.getSubject(), pageable);
	}

	@GetMapping("/me/monthly")
	public MonthlyAttendanceReport getMyMonthlyReport(@AuthenticationPrincipal Jwt jwt,
			@RequestParam int year, @RequestParam int month) {
		return attendanceService.getMyMonthlyReport(jwt.getSubject(), year, month);
	}

	@GetMapping("/daily")
	public Page<AttendanceResponse> getDailyRecords(@RequestParam LocalDate date,
			@PageableDefault(size = 50) Pageable pageable) {
		return attendanceService.getDailyRecords(date, pageable);
	}

	@GetMapping("/employees/{employeeId}")
	public Page<AttendanceResponse> getEmployeeHistory(@PathVariable Long employeeId,
			@PageableDefault(size = 20, sort = "attendanceDate", direction = Sort.Direction.DESC) Pageable pageable) {
		return attendanceService.getEmployeeHistory(employeeId, pageable);
	}

	@GetMapping("/reports/monthly")
	public MonthlyAttendanceReport getMonthlyReport(@RequestParam int year, @RequestParam int month) {
		return attendanceService.getMonthlyReport(year, month);
	}
}