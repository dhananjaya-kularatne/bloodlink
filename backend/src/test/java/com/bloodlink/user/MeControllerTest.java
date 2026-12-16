package com.bloodlink.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import com.bloodlink.TestcontainersConfiguration;
import com.bloodlink.auth.RolesClaimConverter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class MeControllerTest {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private AppUserRepository users;

	@Autowired
	private JdbcTemplate jdbc;

	// CASCADE also clears rows that point at users, such as donor profiles left by other test classes.
	@BeforeEach
	void emptyTables() {
		jdbc.execute("TRUNCATE hospital, app_user CASCADE");
	}

	@Test
	void requiresSignIn() throws Exception {
		mvc.perform(get("/api/v1/me"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void returnsHospitalAdminAndSavesThem() throws Exception {
		mvc.perform(get("/api/v1/me").with(token("admin-1", "Colombo", " Admin", List.of("hospital_admin"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").isNotEmpty())
				.andExpect(jsonPath("$.username").value("admin-1"))
				.andExpect(jsonPath("$.email").value("admin-1@example.com"))
				.andExpect(jsonPath("$.givenName").value("Colombo"))
				.andExpect(jsonPath("$.familyName").value("Admin"))
				.andExpect(jsonPath("$.roles", contains("hospital_admin")));

		assertThat(users.findByIamSubject("admin-1")).isPresent();
	}

	@Test
	void userWithoutRolesIsDonor() throws Exception {
		mvc.perform(get("/api/v1/me").with(token("donor-1", "Nimal", "Perera", null)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.roles", contains("donor")))
				.andExpect(jsonPath("$.hospitalId").doesNotExist());
	}

	@Test
	void doesNotExposeInternalFields() throws Exception {
		mvc.perform(get("/api/v1/me").with(token("donor-2", "Ayesha", "Silva", null)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.iamSubject").doesNotExist())
				.andExpect(jsonPath("$.createdAt").doesNotExist())
				.andExpect(jsonPath("$.updatedAt").doesNotExist());
	}

	// A signed-in request whose roles go through the same converter as real tokens.
	private static RequestPostProcessor token(String subject, String givenName, String familyName,
			List<String> roles) {
		return jwt()
				.jwt(builder -> {
					builder.subject(subject)
							.claim("username", subject)
							.claim("email", subject + "@example.com")
							.claim("given_name", givenName)
							.claim("family_name", familyName);
					if (roles != null) {
						builder.claim("roles", roles);
					}
				})
				.authorities(new RolesClaimConverter());
	}

}
