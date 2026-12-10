package com.ems.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ems.dto.DepartmentRequest;
import com.ems.dto.DepartmentResponse;
import com.ems.entity.Department;
import com.ems.exception.ConflictException;
import com.ems.repository.DepartmentRepository;
import com.ems.repository.EmployeeRepository;

@ExtendWith(MockitoExtension.class)
class DepartmentServiceTest {

	@Mock
	private DepartmentRepository departmentRepository;

	@Mock
	private EmployeeRepository employeeRepository;

	@InjectMocks
	private DepartmentService departmentService;

	@Test
	void createDepartmentTrimsNameAndSavesDepartment() {
		when(departmentRepository.existsByNameIgnoreCase("Engineering")).thenReturn(false);
		when(departmentRepository.save(any(Department.class))).thenAnswer(invocation -> invocation.getArgument(0));

		DepartmentResponse response = departmentService.createDepartment(
				new DepartmentRequest(" Engineering ", " Product development "));

		assertEquals("Engineering", response.name());
		assertEquals("Product development", response.description());
	}

	@Test
	void createDepartmentRejectsDuplicateName() {
		when(departmentRepository.existsByNameIgnoreCase("Engineering")).thenReturn(true);

		assertThrows(ConflictException.class,
				() -> departmentService.createDepartment(new DepartmentRequest("Engineering", null)));
		verify(departmentRepository, never()).save(any(Department.class));
	}

	@Test
	void deleteDepartmentRejectsDepartmentWithEmployees() {
		Department department = new Department("Engineering", null);
		when(departmentRepository.findById(4L)).thenReturn(Optional.of(department));
		when(employeeRepository.existsByDepartment_Id(4L)).thenReturn(true);

		assertThrows(ConflictException.class, () -> departmentService.deleteDepartment(4L));
		verify(departmentRepository, never()).delete(department);
	}
}