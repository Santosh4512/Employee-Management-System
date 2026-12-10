package com.ems.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ems.dto.DepartmentRequest;
import com.ems.dto.DepartmentResponse;
import com.ems.entity.Department;
import com.ems.exception.ConflictException;
import com.ems.exception.ResourceNotFoundException;
import com.ems.repository.DepartmentRepository;
import com.ems.repository.EmployeeRepository;

@Service
@Transactional
public class DepartmentService {

	private final DepartmentRepository departmentRepository;
	private final EmployeeRepository employeeRepository;

	public DepartmentService(DepartmentRepository departmentRepository, EmployeeRepository employeeRepository) {
		this.departmentRepository = departmentRepository;
		this.employeeRepository = employeeRepository;
	}

	@Transactional(readOnly = true)
	public List<DepartmentResponse> getAllDepartments() {
		return departmentRepository.findAll(Sort.by(Sort.Direction.ASC, "name")).stream()
				.map(this::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public DepartmentResponse getDepartment(Long id) {
		return toResponse(findDepartment(id));
	}

	public DepartmentResponse createDepartment(DepartmentRequest request) {
		String name = request.name().trim();
		if (departmentRepository.existsByNameIgnoreCase(name)) {
			throw new ConflictException("A department with that name already exists.");
		}
		Department department = new Department(name, cleanDescription(request.description()));
		return toResponse(departmentRepository.save(department));
	}

	public DepartmentResponse updateDepartment(Long id, DepartmentRequest request) {
		Department department = findDepartment(id);
		String name = request.name().trim();
		if (departmentRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
			throw new ConflictException("A department with that name already exists.");
		}
		department.setName(name);
		department.setDescription(cleanDescription(request.description()));
		return toResponse(departmentRepository.save(department));
	}

	public void deleteDepartment(Long id) {
		Department department = findDepartment(id);
		if (employeeRepository.existsByDepartment_Id(id)) {
			throw new ConflictException("Move or remove this department's employees before deleting it.");
		}
		departmentRepository.delete(department);
	}

	private Department findDepartment(Long id) {
		return departmentRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Department " + id + " was not found."));
	}

	private DepartmentResponse toResponse(Department department) {
		return new DepartmentResponse(department.getId(), department.getName(), department.getDescription());
	}

	private String cleanDescription(String description) {
		return description == null || description.isBlank() ? null : description.trim();
	}
}