package com.ems.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.ems.entity.Department;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

	boolean existsByNameIgnoreCase(String name);

	boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

	@Query("""
			SELECT department.id AS departmentId,
				department.name AS departmentName,
				COUNT(employee.id) AS employeeCount
			FROM Department department
			LEFT JOIN Employee employee ON employee.department = department
			GROUP BY department.id, department.name
			ORDER BY department.name
			""")
	List<DepartmentEmployeeCount> countEmployeesByDepartment();

	interface DepartmentEmployeeCount {
		Long getDepartmentId();

		String getDepartmentName();

		long getEmployeeCount();
	}
}