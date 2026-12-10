package com.ems.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ems.dto.EmployeeRequest;
import com.ems.dto.EmployeeResponse;
import com.ems.entity.Department;
import com.ems.entity.Employee;
import com.ems.exception.ConflictException;
import com.ems.exception.ResourceNotFoundException;
import com.ems.repository.AttendanceRepository;
import com.ems.repository.DepartmentRepository;
import com.ems.repository.EmployeeRepository;
import com.ems.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

	@Mock
	private EmployeeRepository employeeRepository;

	@Mock
	private DepartmentRepository departmentRepository;

	@Mock
	private AttendanceRepository attendanceRepository;

	@Mock
	private UserRepository userRepository;

	@InjectMocks
	private EmployeeService employeeService;

	@Test
	void createEmployeeNormalizesEmailAndAssignsDepartment() {
		Department department = new Department("Engineering", null);
		when(employeeRepository.existsByEmailIgnoreCase("jane@example.com")).thenReturn(false);
		when(departmentRepository.findById(2L)).thenReturn(Optional.of(department));
		when(employeeRepository.save(any(Employee.class))).thenAnswer(invocation -> invocation.getArgument(0));

		EmployeeResponse response = employeeService.createEmployee(new EmployeeRequest(
				"Jane", "Doe", " Jane@Example.com ", null, "Developer", LocalDate.of(2024, 1, 15), 2L));

		assertEquals("jane@example.com", response.email());
		assertEquals("Engineering", response.departmentName());
		assertEquals(true, response.active());
	}

	@Test
	void createEmployeeRejectsDuplicateEmail() {
		when(employeeRepository.existsByEmailIgnoreCase("jane@example.com")).thenReturn(true);

		assertThrows(ConflictException.class, () -> employeeService.createEmployee(new EmployeeRequest(
				"Jane", "Doe", "jane@example.com", null, "Developer", LocalDate.of(2024, 1, 15), 2L)));
	}

	@Test
	void createEmployeeRejectsMissingDepartment() {
		when(employeeRepository.existsByEmailIgnoreCase("jane@example.com")).thenReturn(false);
		when(departmentRepository.findById(2L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> employeeService.createEmployee(new EmployeeRequest(
				"Jane", "Doe", "jane@example.com", null, "Developer", LocalDate.of(2024, 1, 15), 2L)));
	}
}