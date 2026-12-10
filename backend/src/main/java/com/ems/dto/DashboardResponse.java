package com.ems.dto;

import java.time.LocalDate;
import java.util.List;

public record DashboardResponse(
		long totalEmployees,
		long activeEmployees,
		LocalDate attendanceDate,
		long checkInsToday,
		long completedCheckoutsToday,
		long openShiftsToday,
		double attendanceRatePercent,
		List<DepartmentEmployeeCount> departments,
		List<RecentEmployeeSummary> recentEmployees) {
}