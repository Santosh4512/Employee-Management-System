package com.ems.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ems.entity.Attendance;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

	boolean existsByEmployee_Id(Long employeeId);

	Optional<Attendance> findByEmployee_IdAndAttendanceDate(Long employeeId, LocalDate attendanceDate);

	Page<Attendance> findByAttendanceDate(LocalDate attendanceDate, Pageable pageable);

	Page<Attendance> findByEmployee_IdOrderByAttendanceDateDesc(Long employeeId, Pageable pageable);

	Page<Attendance> findByEmployee_IdAndAttendanceDateBetweenOrderByAttendanceDateDesc(
			Long employeeId, LocalDate startDate, LocalDate endDate, Pageable pageable);

	List<Attendance> findByEmployee_IdAndAttendanceDateBetweenOrderByAttendanceDateDesc(
			Long employeeId, LocalDate startDate, LocalDate endDate);

	long countByAttendanceDateBetween(LocalDate startDate, LocalDate endDate);

	long countByAttendanceDateBetweenAndCheckOutAtIsNotNull(LocalDate startDate, LocalDate endDate);

	long countByAttendanceDateBetweenAndCheckOutAtIsNull(LocalDate startDate, LocalDate endDate);

	long countByAttendanceDate(LocalDate attendanceDate);

	long countByAttendanceDateAndCheckOutAtIsNotNull(LocalDate attendanceDate);

	long countByAttendanceDateAndCheckOutAtIsNull(LocalDate attendanceDate);

	@Query("""
			SELECT employee.department.name AS departmentName,
				COUNT(attendance) AS attendanceDays,
				SUM(CASE WHEN attendance.checkOutAt IS NOT NULL THEN 1 ELSE 0 END) AS completedDays,
				SUM(CASE WHEN attendance.checkOutAt IS NULL THEN 1 ELSE 0 END) AS openShifts
			FROM Attendance attendance
			JOIN attendance.employee employee
			WHERE attendance.attendanceDate BETWEEN :startDate AND :endDate
			GROUP BY employee.department.name
			ORDER BY employee.department.name
			""")
	List<DepartmentAttendanceStats> summarizeByDepartment(
			@Param("startDate") LocalDate startDate,
			@Param("endDate") LocalDate endDate);

	interface DepartmentAttendanceStats {
		String getDepartmentName();

		long getAttendanceDays();

		long getCompletedDays();

		long getOpenShifts();
	}
}