package com.ems.controller;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.ems.entity.Department;
import com.ems.entity.Employee;
import com.ems.entity.UserAccount;
import com.ems.entity.UserRole;
import com.ems.repository.AttendanceRepository;
import com.ems.repository.DepartmentRepository;
import com.ems.repository.EmployeeRepository;
import com.ems.repository.UserRepository;
import com.ems.service.JwtService;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:ems;DB_CLOSE_DELAY=-1",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"app.jwt.secret=0123456789012345678901234567890123456789012345678901234567890123",
		"app.jwt.issuer=employee-management-system-test",
		"app.jwt.expiration=PT15M"
})
class AttendanceApiTest {

	@Autowired
	private WebApplicationContext applicationContext;

	@Autowired
	private AttendanceRepository attendanceRepository;

	@Autowired
	private DepartmentRepository departmentRepository;

	@Autowired
	private EmployeeRepository employeeRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JwtService jwtService;

	private MockMvc mockMvc;
	private String adminToken;
	private Long employeeId;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.webAppContextSetup(applicationContext)
				.apply(SecurityMockMvcConfigurers.springSecurity())
				.build();
		attendanceRepository.deleteAll();
		userRepository.deleteAll();
		employeeRepository.deleteAll();
		departmentRepository.deleteAll();

		Department department = departmentRepository.save(new Department("Engineering", "Product development"));
		Employee employee = employeeRepository.save(new Employee("Ava", "Patel", "ava@example.com", null,
				"Developer", LocalDate.of(2024, 1, 15), department));
		employeeId = employee.getId();
		UserAccount admin = userRepository.save(new UserAccount(
				"admin@example.com", passwordEncoder.encode("AdminPassword123!"), UserRole.ADMIN));
		adminToken = jwtService.createAccessToken(admin);
	}

	@Test
	void employeeCanCheckInCheckOutAndViewOwnReports() throws Exception {
		mockMvc.perform(get("/api/attendance/me").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/api/auth/register")
					.contentType(MediaType.APPLICATION_JSON)
					.content("{\"email\":\"ava@example.com\",\"password\":\"Password123!\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.role").value("EMPLOYEE"));

		UserAccount linkedUser = userRepository.findByEmailIgnoreCase("ava@example.com").orElseThrow();
		assertNotNull(linkedUser.getEmployee());
		
		MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
					.contentType(MediaType.APPLICATION_JSON)
					.content("{\"email\":\"ava@example.com\",\"password\":\"Password123!\"}"))
				.andExpect(status().isOk())
				.andReturn();
		String employeeToken = JsonPath.read(loginResult.getResponse().getContentAsString(), "$.accessToken");
		String bearerToken = "Bearer " + employeeToken;

		mockMvc.perform(patch("/api/attendance/check-out").header("Authorization", bearerToken))
				.andExpect(status().isConflict());

		mockMvc.perform(post("/api/attendance/check-in").header("Authorization", bearerToken))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.employeeId").value(employeeId))
				.andExpect(jsonPath("$.status").value("CHECKED_IN"));

		mockMvc.perform(delete("/api/employees/{id}", employeeId)
					.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isConflict());

		mockMvc.perform(get("/api/dashboard").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.checkInsToday").value(1))
				.andExpect(jsonPath("$.openShiftsToday").value(1))
				.andExpect(jsonPath("$.attendanceRatePercent").value(100.0));

		mockMvc.perform(post("/api/attendance/check-in").header("Authorization", bearerToken))
				.andExpect(status().isConflict());

		LocalDate today = LocalDate.now(Clock.systemUTC());
		YearMonth currentMonth = YearMonth.from(today);

		mockMvc.perform(get("/api/attendance/me").header("Authorization", bearerToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].employeeId").value(employeeId));

		mockMvc.perform(get("/api/attendance/me/monthly")
					.header("Authorization", bearerToken)
					.param("year", String.valueOf(currentMonth.getYear()))
					.param("month", String.valueOf(currentMonth.getMonthValue())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.attendanceDays").value(1))
				.andExpect(jsonPath("$.openShifts").value(1));

		mockMvc.perform(get("/api/attendance/daily")
					.header("Authorization", "Bearer " + adminToken)
					.param("date", today.toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].employeeName").value("Ava Patel"));

		mockMvc.perform(get("/api/attendance/employees/{id}", employeeId)
					.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].attendanceDate").value(today.toString()));

		mockMvc.perform(get("/api/attendance/daily")
					.header("Authorization", bearerToken)
					.param("date", today.toString()))
				.andExpect(status().isForbidden());

		mockMvc.perform(patch("/api/attendance/check-out").header("Authorization", bearerToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CHECKED_OUT"));

		mockMvc.perform(patch("/api/attendance/check-out").header("Authorization", bearerToken))
				.andExpect(status().isConflict());

		mockMvc.perform(get("/api/attendance/me/monthly")
					.header("Authorization", bearerToken)
				.param("year", String.valueOf(currentMonth.getYear()))
				.param("month", String.valueOf(currentMonth.getMonthValue())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.completedDays").value(1))
				.andExpect(jsonPath("$.openShifts").value(0));

		mockMvc.perform(get("/api/attendance/reports/monthly")
					.header("Authorization", "Bearer " + adminToken)
					.param("year", String.valueOf(currentMonth.getYear()))
					.param("month", String.valueOf(currentMonth.getMonthValue())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.attendanceDays").value(1))
				.andExpect(jsonPath("$.departments[0].departmentName").value("Engineering"));
	}
}