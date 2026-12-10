package com.ems.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EmployeeRequest(
		@NotBlank @Size(max = 60) String firstName,
		@NotBlank @Size(max = 60) String lastName,
		@NotBlank @Email @Size(max = 160) String email,
		@Size(max = 30) String phone,
		@NotBlank @Size(max = 100) String jobTitle,
		@NotNull LocalDate hireDate,
		@NotNull Long departmentId) {
}