package com.ems.dto;

import java.time.Instant;
import java.time.LocalDate;

public record AttendanceResponse(
		Long id,
		Long employeeId,
		String employeeName,
		String departmentName,
		LocalDate attendanceDate,
		Instant checkInAt,
		Instant checkOutAt,
		String status) {
}