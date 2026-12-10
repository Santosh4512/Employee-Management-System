package com.ems.dto;

import com.ems.entity.UserRole;

public record UserResponse(Long id, String email, UserRole role) {
}