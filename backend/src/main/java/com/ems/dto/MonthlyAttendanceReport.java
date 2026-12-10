package com.ems.dto;

import java.util.List;

public record MonthlyAttendanceReport(
		int year,
		int month,
		long attendanceDays,
		long completedDays,
		long openShifts,
		List<DepartmentAttendanceSummary> departments) {
}