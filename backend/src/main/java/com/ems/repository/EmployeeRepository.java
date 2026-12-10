package com.ems.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ems.entity.Employee;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

	boolean existsByEmailIgnoreCase(String email);

	long countByActiveTrue();

	List<Employee> findTop5ByOrderByCreatedAtDesc();

	java.util.Optional<Employee> findByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

	boolean existsByDepartment_Id(Long departmentId);

	Page<Employee> findByDepartment_Id(Long departmentId, Pageable pageable);

	@Query("""
			SELECT employee FROM Employee employee
			WHERE (:search IS NULL
				OR LOWER(CONCAT(CONCAT(employee.firstName, ' '), employee.lastName))
					LIKE LOWER(CONCAT('%', :search, '%'))
				OR LOWER(employee.email) LIKE LOWER(CONCAT('%', :search, '%')))
			AND (:departmentId IS NULL OR employee.department.id = :departmentId)
			""")
	Page<Employee> searchEmployees(@Param("search") String search,
			@Param("departmentId") Long departmentId, Pageable pageable);
}