package com.ems.dto;

import java.time.Instant;

public record RecentEmployeeSummary(
		Long id,
		String firstName,
		String lastName,
		String email,
		String departmentName,
		Instant createdAt) {
}