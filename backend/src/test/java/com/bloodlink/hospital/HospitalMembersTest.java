package com.bloodlink.hospital;

import static com.bloodlink.TestTokens.donor;
import static com.bloodlink.TestTokens.hospitalAdmin;
import static com.bloodlink.TestTokens.hospitalStaff;
import static com.bloodlink.TestTokens.platformAdmin;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.bloodlink.FakeIamRoles;
import com.bloodlink.TestApi;
import com.bloodlink.TestcontainersConfiguration;
import com.bloodlink.auth.Role;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class HospitalMembersTest {

	private static final String NO_ACCOUNT =
			"No BloodLink account uses this email. Ask them to sign up and sign in to BloodLink first.";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private FakeIamRoles iamRoles;

	private String colombo;

	@BeforeEach
	void setUp() throws Exception {
		jdbc.execute("TRUNCATE hospital, app_user CASCADE");
		iamRoles.reset();
		colombo = createHospital("Colombo General", "COLOMBO");
	}

	@Test
	void linkedUserSeesTheirHospitalInMe() throws Exception {
		signIn(hospitalAdmin("ha"));

		mvc.perform(addMember(colombo, "HA@Example.com", "hospital_admin"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.email").value("ha@example.com"));

		mvc.perform(get("/api/v1/me").with(hospitalAdmin("ha")))
				.andExpect(jsonPath("$.hospitalId").value(colombo));
	}

	@Test
	void membersAreListed() throws Exception {
		signIn(hospitalAdmin("ha"));
		signIn(hospitalStaff("hs"));
		mvc.perform(addMember(colombo, "ha@example.com", "hospital_admin"));
		mvc.perform(addMember(colombo, "hs@example.com", "hospital_staff"));

		mvc.perform(get("/api/v1/hospitals/{id}/members", colombo).with(platformAdmin("pa")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].email", contains("ha@example.com", "hs@example.com")));
	}

	@Test
	void emailThatNeverSignedInIs404() throws Exception {
		mvc.perform(addMember(colombo, "nobody@example.com", "hospital_staff"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value(NO_ACCOUNT));
	}

	@Test
	void addingASignedUpAccountGivesItTheRoleInChoreo() throws Exception {
		signIn(donor("d"));

		mvc.perform(addMember(colombo, "d@example.com", "hospital_admin"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.role").value("hospital_admin"));
		assertThat(iamRoles.rolesOf("d")).containsExactly(Role.HOSPITAL_ADMIN);

		// Their old token has no role yet, but it must not undo the new one.
		signIn(donor("d"));
		mvc.perform(get("/api/v1/hospitals/{id}/members", colombo).with(platformAdmin("pa")))
				.andExpect(jsonPath("$[0].role").value("hospital_admin"));
		mvc.perform(get("/api/v1/hospitals/mine").with(hospitalAdmin("d")))
				.andExpect(status().isOk());
	}

	@Test
	void changingARoleSwapsItInChoreo() throws Exception {
		signIn(donor("d"));
		mvc.perform(addMember(colombo, "d@example.com", "hospital_staff"));

		mvc.perform(addMember(colombo, "d@example.com", "hospital_admin"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.role").value("hospital_admin"));
		assertThat(iamRoles.rolesOf("d")).containsExactly(Role.HOSPITAL_ADMIN);
	}

	@Test
	void platformAdminsCannotBeLinked() throws Exception {
		signIn(platformAdmin("other-pa"));

		mvc.perform(addMember(colombo, "other-pa@example.com", "hospital_staff"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value(NO_ACCOUNT));
		assertThat(iamRoles.rolesOf("other-pa")).isEmpty();
	}

	@Test
	void nothingIsLinkedWhenChoreoFails() throws Exception {
		signIn(donor("d"));
		iamRoles.setFailing(true);

		mvc.perform(addMember(colombo, "d@example.com", "hospital_staff"))
				.andExpect(status().isBadGateway());
		mvc.perform(get("/api/v1/hospitals/{id}/members", colombo).with(platformAdmin("pa")))
				.andExpect(jsonPath("$").isEmpty());
	}

	@Test
	void onlyHospitalRolesCanBeGiven() throws Exception {
		signIn(donor("d"));

		mvc.perform(addMember(colombo, "d@example.com", "platform_admin"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.role").exists());
	}

	@Test
	void invalidEmailIsRejected() throws Exception {
		mvc.perform(addMember(colombo, "not-an-email", "hospital_staff"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.email").exists());
	}

	@Test
	void unknownHospitalIs404() throws Exception {
		signIn(hospitalAdmin("ha"));

		mvc.perform(addMember(UUID.randomUUID().toString(), "ha@example.com", "hospital_admin"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Hospital not found."));
	}

	@Test
	void userCannotBelongToTwoHospitals() throws Exception {
		String kandy = createHospital("Kandy Teaching", "KANDY");
		signIn(hospitalStaff("hs"));
		mvc.perform(addMember(colombo, "hs@example.com", "hospital_staff")).andExpect(status().isCreated());

		mvc.perform(addMember(kandy, "hs@example.com", "hospital_staff"))
				.andExpect(status().isConflict());
	}

	@Test
	void removedMemberLosesTheirHospital() throws Exception {
		signIn(donor("hs"));
		String body = mvc.perform(addMember(colombo, "hs@example.com", "hospital_staff"))
				.andReturn().getResponse().getContentAsString();
		String userId = JsonPath.read(body, "$.id");

		mvc.perform(delete("/api/v1/hospitals/{id}/members/{userId}", colombo, userId).with(platformAdmin("pa")))
				.andExpect(status().isNoContent());
		mvc.perform(get("/api/v1/me").with(hospitalStaff("hs")))
				.andExpect(jsonPath("$.hospitalId").doesNotExist());
		assertThat(iamRoles.rolesOf("hs")).isEmpty();
		mvc.perform(delete("/api/v1/hospitals/{id}/members/{userId}", colombo, userId).with(platformAdmin("pa")))
				.andExpect(status().isNotFound());
	}

	@Test
	void onlyPlatformAdminsManageMembers() throws Exception {
		signIn(hospitalStaff("hs"));
		for (RequestPostProcessor user : new RequestPostProcessor[] { hospitalAdmin("ha"), hospitalStaff("hs"),
				donor("d") }) {
			mvc.perform(get("/api/v1/hospitals/{id}/members", colombo).with(user))
					.andExpect(status().isForbidden());
			mvc.perform(post("/api/v1/hospitals/{id}/members", colombo).with(user)
					.contentType(MediaType.APPLICATION_JSON)
					.content(TestApi.memberJson("hs@example.com", "hospital_staff")))
					.andExpect(status().isForbidden());
		}
	}

	private void signIn(RequestPostProcessor user) throws Exception {
		mvc.perform(get("/api/v1/me").with(user)).andExpect(status().isOk());
	}

	private static RequestBuilder addMember(String hospitalId, String email, String role) {
		return post("/api/v1/hospitals/{id}/members", hospitalId).with(platformAdmin("pa"))
				.contentType(MediaType.APPLICATION_JSON)
				.content(TestApi.memberJson(email, role));
	}

	private String createHospital(String name, String district) throws Exception {
		String body = mvc.perform(post("/api/v1/hospitals").with(platformAdmin("pa"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \"" + name + "\", \"district\": \"" + district + "\"}"))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		return JsonPath.read(body, "$.id");
	}

}
