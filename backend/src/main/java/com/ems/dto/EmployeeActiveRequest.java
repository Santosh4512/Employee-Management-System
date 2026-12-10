package com.ems.dto;

import jakarta.validation.constraints.NotNull;

public record EmployeeActiveRequest(@NotNull Boolean active) {
}