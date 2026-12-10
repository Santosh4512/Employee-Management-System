package com.ems.dto;

public record DepartmentAttendanceSummary(
		String departmentName,
		long attendanceDays,
		long completedDays,
		long openShifts) {
}