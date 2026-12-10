package com.ems.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ems.dto.AuthResponse;
import com.ems.dto.LoginRequest;
import com.ems.dto.RegisterRequest;
import com.ems.dto.UserResponse;
import com.ems.entity.UserAccount;
import com.ems.entity.UserRole;
import com.ems.repository.EmployeeRepository;
import com.ems.exception.ConflictException;
import com.ems.exception.BadRequestException;
import com.ems.exception.ResourceNotFoundException;
import com.ems.repository.UserRepository;

@Service
@Transactional
public class AuthService {

	private static final int MAX_BCRYPT_PASSWORD_BYTES = 72;

	private final UserRepository userRepository;
	private final EmployeeRepository employeeRepository;
	private final PasswordEncoder passwordEncoder;
	private final AuthenticationManager authenticationManager;
	private final JwtService jwtService;

	public AuthService(UserRepository userRepository, EmployeeRepository employeeRepository, PasswordEncoder passwordEncoder,
			AuthenticationManager authenticationManager, JwtService jwtService) {
		this.userRepository = userRepository;
		this.employeeRepository = employeeRepository;
		this.passwordEncoder = passwordEncoder;
		this.authenticationManager = authenticationManager;
		this.jwtService = jwtService;
	}

	public UserResponse register(RegisterRequest request) {
		String email = normalizeEmail(request.email());
		if (userRepository.existsByEmailIgnoreCase(email)) {
			throw new ConflictException("An account with that email already exists.");
		}
		validateBcryptLength(request.password());
		UserAccount user = new UserAccount(email, passwordEncoder.encode(request.password()), UserRole.EMPLOYEE);
		employeeRepository.findByEmailIgnoreCase(email).ifPresent(user::setEmployee);
		return toResponse(userRepository.save(user));
	}

	public AuthResponse login(LoginRequest request) {
		String email = normalizeEmail(request.email());
		validateBcryptLength(request.password());
		authenticationManager.authenticate(
				UsernamePasswordAuthenticationToken.unauthenticated(email, request.password()));
		UserAccount user = userRepository.findByEmailIgnoreCase(email)
				.orElseThrow(() -> new ResourceNotFoundException("Account was not found."));
		return new AuthResponse(jwtService.createAccessToken(user), "Bearer",
				jwtService.getTokenLifetimeSeconds(), toResponse(user));
	}

	public void logout(String email) {
		UserAccount user = userRepository.findByEmailIgnoreCase(email)
				.orElseThrow(() -> new ResourceNotFoundException("Account was not found."));
		user.incrementTokenVersion();
	}

	private String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private void validateBcryptLength(String password) {
		if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BCRYPT_PASSWORD_BYTES) {
			throw new BadRequestException("Password must be no more than 72 UTF-8 bytes for BCrypt.");
		}
	}

	private UserResponse toResponse(UserAccount user) {
		return new UserResponse(user.getId(), user.getEmail(), user.getRole());
	}
}