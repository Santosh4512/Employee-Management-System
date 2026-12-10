package com.ems.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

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
class EmployeeManagementApiTest {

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

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.webAppContextSetup(applicationContext)
				.apply(SecurityMockMvcConfigurers.springSecurity())
				.build();
		attendanceRepository.deleteAll();
		userRepository.deleteAll();
		employeeRepository.deleteAll();
		departmentRepository.deleteAll();
		UserAccount admin = userRepository.save(new UserAccount(
				"admin@example.com", passwordEncoder.encode("AdminPassword123!"), UserRole.ADMIN));
		adminToken = jwtService.createAccessToken(admin);
	}

	@Test
	void departmentAndEmployeeEndpointsWorkTogether() throws Exception {
		mockMvc.perform(withAdminToken(post("/api/departments"))
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"name":"Engineering","description":"Product development"}
							"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.name").value("Engineering"));

		Long departmentId = departmentRepository.findAll().get(0).getId();

		mockMvc.perform(withAdminToken(get("/api/departments")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(departmentId));

		mockMvc.perform(withAdminToken(get("/api/departments/{id}", departmentId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(departmentId));

		mockMvc.perform(withAdminToken(put("/api/departments/{id}", departmentId))
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"name":"Engineering","description":"Software engineering"}
							"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.description").value("Software engineering"));

		mockMvc.perform(withAdminToken(post("/api/employees"))
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"firstName":"Jane","lastName":"Doe","email":"jane@example.com","phone":"+1-555-0100","jobTitle":"Software Engineer","hireDate":"2024-01-15","departmentId":%d}
							""".formatted(departmentId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.departmentName").value("Engineering"));

		Long employeeId = employeeRepository.findAll().get(0).getId();

		mockMvc.perform(withAdminToken(get("/api/dashboard")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalEmployees").value(1))
				.andExpect(jsonPath("$.activeEmployees").value(1))
				.andExpect(jsonPath("$.checkInsToday").value(0))
				.andExpect(jsonPath("$.attendanceRatePercent").value(0.0))
				.andExpect(jsonPath("$.departments[0].employeeCount").value(1))
				.andExpect(jsonPath("$.recentEmployees[0].email").value("jane@example.com"))
				.andExpect(jsonPath("$.recentEmployees[0].createdAt").isNotEmpty());

		mockMvc.perform(withAdminToken(get("/api/employees"))
					.param("search", "Jane")
					.param("departmentId", departmentId.toString())
					.param("page", "0")
					.param("size", "10")
					.param("sort", "lastName,asc"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.page.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].email").value("jane@example.com"));

		mockMvc.perform(withAdminToken(get("/api/departments/{id}/employees", departmentId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].id").value(employeeId));

		mockMvc.perform(withAdminToken(get("/api/employees/{id}", employeeId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.firstName").value("Jane"));

		mockMvc.perform(withAdminToken(patch("/api/employees/{id}/active", employeeId))
					.contentType(MediaType.APPLICATION_JSON)
					.content("{\"active\":false}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.active").value(false));

		mockMvc.perform(withAdminToken(put("/api/employees/{id}", employeeId))
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"firstName":"Jane","lastName":"Doe-Smith","email":"jane@example.com","phone":"+1-555-0101","jobTitle":"Senior Software Engineer","hireDate":"2024-01-15","departmentId":%d}
							""".formatted(departmentId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.lastName").value("Doe-Smith"));

		mockMvc.perform(withAdminToken(delete("/api/employees/{id}", employeeId)))
				.andExpect(status().isNoContent());

		mockMvc.perform(withAdminToken(delete("/api/departments/{id}", departmentId)))
				.andExpect(status().isNoContent());
	}

	@Test
	void invalidDepartmentRequestReturnsFieldErrors() throws Exception {
		mockMvc.perform(withAdminToken(post("/api/departments"))
					.contentType(MediaType.APPLICATION_JSON)
					.content("{\"name\":\" \",\"description\":\"Invalid\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.validationErrors.name").exists());
	}

	@Test
	void viteOriginCanCompleteCorsPreflight() throws Exception {
		mockMvc.perform(options("/api/auth/login")
					.header("Origin", "http://127.0.0.1:5174")
					.header("Access-Control-Request-Method", "POST")
					.header("Access-Control-Request-Headers", "authorization,content-type"))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", "http://127.0.0.1:5174"));
	}

	@Test
	void healthEndpointIsPubliclyAccessible() throws Exception {
		mockMvc.perform(get("/api/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"));
	}

	@Test
	void registrationLoginRoleAuthorizationAndLogoutRevocationWork() throws Exception {
		mockMvc.perform(post("/api/auth/register")
					.contentType(MediaType.APPLICATION_JSON)
					.content("{\"email\":\"employee@example.com\",\"password\":\"Password123!\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.role").value("EMPLOYEE"))
				.andExpect(jsonPath("$.passwordHash").doesNotExist());

		UserAccount registeredUser = userRepository.findByEmailIgnoreCase("employee@example.com").orElseThrow();
		assertNotEquals("Password123!", registeredUser.getPasswordHash());
		assertTrue(passwordEncoder.matches("Password123!", registeredUser.getPasswordHash()));

		MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
					.contentType(MediaType.APPLICATION_JSON)
					.content("{\"email\":\"employee@example.com\",\"password\":\"Password123!\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tokenType").value("Bearer"))
				.andExpect(jsonPath("$.user.role").value("EMPLOYEE"))
				.andReturn();
		String employeeToken = JsonPath.read(loginResult.getResponse().getContentAsString(), "$.accessToken");

		mockMvc.perform(get("/api/departments").header("Authorization", "Bearer " + employeeToken))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/dashboard").header("Authorization", "Bearer " + employeeToken))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + employeeToken))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/departments").header("Authorization", "Bearer " + employeeToken))
				.andExpect(status().isUnauthorized());
	}

	private MockHttpServletRequestBuilder withAdminToken(MockHttpServletRequestBuilder request) {
		return request.header("Authorization", "Bearer " + adminToken);
	}
}