package com.ems.dto;

import java.time.LocalDate;

public record EmployeeResponse(
		Long id,
		String firstName,
		String lastName,
		String email,
		String phone,
		String jobTitle,
		LocalDate hireDate,
		boolean active,
		Long departmentId,
		String departmentName) {
}