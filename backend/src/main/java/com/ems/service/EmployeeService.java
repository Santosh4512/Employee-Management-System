package com.ems.service;

import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ems.dto.EmployeeActiveRequest;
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

@Service
@Transactional
public class EmployeeService {

	private final EmployeeRepository employeeRepository;
	private final DepartmentRepository departmentRepository;
	private final AttendanceRepository attendanceRepository;
	private final UserRepository userRepository;

	public EmployeeService(EmployeeRepository employeeRepository, DepartmentRepository departmentRepository,
			AttendanceRepository attendanceRepository, UserRepository userRepository) {
		this.employeeRepository = employeeRepository;
		this.departmentRepository = departmentRepository;
		this.attendanceRepository = attendanceRepository;
		this.userRepository = userRepository;
	}

	@Transactional(readOnly = true)
	public Page<EmployeeResponse> searchEmployees(String search, Long departmentId, Pageable pageable) {
		if (departmentId != null && !departmentRepository.existsById(departmentId)) {
			throw new ResourceNotFoundException("Department " + departmentId + " was not found.");
		}
		String normalizedSearch = search == null || search.isBlank() ? null : search.trim();
		return employeeRepository.searchEmployees(normalizedSearch, departmentId, pageable).map(this::toResponse);
	}

	@Transactional(readOnly = true)
	public Page<EmployeeResponse> getEmployeesForDepartment(Long departmentId, Pageable pageable) {
		if (!departmentRepository.existsById(departmentId)) {
			throw new ResourceNotFoundException("Department " + departmentId + " was not found.");
		}
		return employeeRepository.findByDepartment_Id(departmentId, pageable).map(this::toResponse);
	}

	@Transactional(readOnly = true)
	public EmployeeResponse getEmployee(Long id) {
		return toResponse(findEmployee(id));
	}

	public EmployeeResponse createEmployee(EmployeeRequest request) {
		String email = normalizeEmail(request.email());
		if (employeeRepository.existsByEmailIgnoreCase(email)) {
			throw new ConflictException("An employee with that email already exists.");
		}
		Department department = findDepartment(request.departmentId());
		Employee employee = new Employee(request.firstName().trim(), request.lastName().trim(), email,
				cleanPhone(request.phone()), request.jobTitle().trim(), request.hireDate(), department);
		return toResponse(employeeRepository.save(employee));
	}

	public EmployeeResponse updateEmployee(Long id, EmployeeRequest request) {
		Employee employee = findEmployee(id);
		String email = normalizeEmail(request.email());
		if (employeeRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
			throw new ConflictException("An employee with that email already exists.");
		}
		Department department = findDepartment(request.departmentId());
		employee.setFirstName(request.firstName().trim());
		employee.setLastName(request.lastName().trim());
		employee.setEmail(email);
		employee.setPhone(cleanPhone(request.phone()));
		employee.setJobTitle(request.jobTitle().trim());
		employee.setHireDate(request.hireDate());
		employee.setDepartment(department);
		return toResponse(employeeRepository.save(employee));
	}

	public EmployeeResponse updateActiveStatus(Long id, EmployeeActiveRequest request) {
		Employee employee = findEmployee(id);
		employee.setActive(request.active());
		return toResponse(employeeRepository.save(employee));
	}

	public void deleteEmployee(Long id) {
		Employee employee = findEmployee(id);
		if (attendanceRepository.existsByEmployee_Id(id)) {
			throw new ConflictException("Employees with attendance history cannot be deleted.");
		}
		if (userRepository.existsByEmployee_Id(id)) {
			throw new ConflictException("Unlink the employee's user account before deleting the employee.");
		}
		employeeRepository.delete(employee);
	}

	private Employee findEmployee(Long id) {
		return employeeRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Employee " + id + " was not found."));
	}

	private Department findDepartment(Long id) {
		return departmentRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Department " + id + " was not found."));
	}

	private EmployeeResponse toResponse(Employee employee) {
		return new EmployeeResponse(employee.getId(), employee.getFirstName(), employee.getLastName(),
				employee.getEmail(), employee.getPhone(), employee.getJobTitle(), employee.getHireDate(),
				employee.isActive(), employee.getDepartment().getId(), employee.getDepartment().getName());
	}

	private String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private String cleanPhone(String phone) {
		return phone == null || phone.isBlank() ? null : phone.trim();
	}
}