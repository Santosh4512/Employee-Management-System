package com.ems.config;

import java.time.LocalDate;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.ems.entity.Department;
import com.ems.entity.Employee;
import com.ems.entity.UserAccount;
import com.ems.entity.UserRole;
import com.ems.repository.DepartmentRepository;
import com.ems.repository.EmployeeRepository;
import com.ems.repository.UserRepository;

@Configuration
@Profile("local")
public class LocalDataSeeder {

	@Bean
	CommandLineRunner seedLocalData(
			DepartmentRepository departmentRepository,
			EmployeeRepository employeeRepository,
			UserRepository userRepository,
			PasswordEncoder passwordEncoder) {
		return args -> {
			if (userRepository.count() > 0) {
				return;
			}
			Department engineering = departmentRepository.save(
					new Department("Engineering", "Product and platform engineering"));
			Department operations = departmentRepository.save(
					new Department("People Operations", "HR, recruiting, and workplace operations"));

			Employee ava = employeeRepository.save(new Employee(
					"Ava", "Patel", "ava@example.com", "+1-555-0101",
					"Software Engineer", LocalDate.of(2024, 1, 15), engineering));
			employeeRepository.save(new Employee(
					"Liam", "Chen", "liam@example.com", "+1-555-0102",
					"People Partner", LocalDate.of(2024, 3, 10), operations));

			userRepository.save(new UserAccount(
					"admin@example.com", passwordEncoder.encode("AdminPassword123!"), UserRole.ADMIN));

			UserAccount employeeUser = new UserAccount(
					"ava@example.com", passwordEncoder.encode("Password123!"), UserRole.EMPLOYEE);
			employeeUser.setEmployee(ava);
			userRepository.save(employeeUser);
		};
	}
}
