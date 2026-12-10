package com.ems.entity;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "attendance", uniqueConstraints = {
		@UniqueConstraint(name = "uk_attendance_employee_date", columnNames = { "employee_id", "attendance_date" })
}, indexes = {
		@Index(name = "idx_attendance_date", columnList = "attendance_date")
})
public class Attendance {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "employee_id", nullable = false, foreignKey = @ForeignKey(name = "fk_attendance_employee"))
	private Employee employee;

	@Column(name = "attendance_date", nullable = false)
	private LocalDate attendanceDate;

	@Column(name = "check_in_at", nullable = false)
	private Instant checkInAt;

	@Column(name = "check_out_at")
	private Instant checkOutAt;

	protected Attendance() {
	}

	public Attendance(Employee employee, LocalDate attendanceDate, Instant checkInAt) {
		this.employee = employee;
		this.attendanceDate = attendanceDate;
		this.checkInAt = checkInAt;
	}

	public Long getId() {
		return id;
	}

	public Employee getEmployee() {
		return employee;
	}

	public LocalDate getAttendanceDate() {
		return attendanceDate;
	}

	public Instant getCheckInAt() {
		return checkInAt;
	}

	public Instant getCheckOutAt() {
		return checkOutAt;
	}

	public void setCheckOutAt(Instant checkOutAt) {
		this.checkOutAt = checkOutAt;
	}
}