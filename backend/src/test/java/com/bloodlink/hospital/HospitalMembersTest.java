package com.bloodlink.hospital;

import static com.bloodlink.TestTokens.donor;
import static com.bloodlink.TestTokens.hospitalAdmin;
import static com.bloodlink.TestTokens.hospitalStaff;
import static com.bloodlink.TestTokens.platformAdmin;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.bloodlink.TestcontainersConfiguration;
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

	private static final String NO_HOSPITAL_ACCOUNT =
			"No hospital account uses this email. Give them a hospital role in Choreo, then ask them to sign in to BloodLink once.";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	private String colombo;

	@BeforeEach
	void setUp() throws Exception {
		jdbc.execute("TRUNCATE hospital, app_user CASCADE");
		colombo = createHospital("Colombo General", "COLOMBO");
	}

	@Test
	void linkedUserSeesTheirHospitalInMe() throws Exception {
		signIn(hospitalAdmin("ha"));

		mvc.perform(addMember(colombo, "HA@Example.com"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.email").value("ha@example.com"));

		mvc.perform(get("/api/v1/me").with(hospitalAdmin("ha")))
				.andExpect(jsonPath("$.hospitalId").value(colombo));
	}

	@Test
	void membersAreListed() throws Exception {
		signIn(hospitalAdmin("ha"));
		signIn(hospitalStaff("hs"));
		mvc.perform(addMember(colombo, "ha@example.com"));
		mvc.perform(addMember(colombo, "hs@example.com"));

		mvc.perform(get("/api/v1/hospitals/{id}/members", colombo).with(platformAdmin("pa")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].email", contains("ha@example.com", "hs@example.com")));
	}

	@Test
	void emailThatNeverSignedInIs404() throws Exception {
		mvc.perform(addMember(colombo, "nobody@example.com"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value(NO_HOSPITAL_ACCOUNT));
	}

	@Test
	void donorsAndPlatformAdminsCannotBeLinked() throws Exception {
		signIn(donor("d"));
		signIn(platformAdmin("other-pa"));

		mvc.perform(addMember(colombo, "d@example.com"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value(NO_HOSPITAL_ACCOUNT));
		mvc.perform(addMember(colombo, "other-pa@example.com"))
				.andExpect(status().isNotFound());
	}

	@Test
	void invalidEmailIsRejected() throws Exception {
		mvc.perform(addMember(colombo, "not-an-email"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.email").exists());
	}

	@Test
	void unknownHospitalIs404() throws Exception {
		signIn(hospitalAdmin("ha"));

		mvc.perform(addMember(UUID.randomUUID().toString(), "ha@example.com"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Hospital not found."));
	}

	@Test
	void userCannotBelongToTwoHospitals() throws Exception {
		String kandy = createHospital("Kandy Teaching", "KANDY");
		signIn(hospitalStaff("hs"));
		mvc.perform(addMember(colombo, "hs@example.com")).andExpect(status().isCreated());

		mvc.perform(addMember(kandy, "hs@example.com"))
				.andExpect(status().isConflict());
	}

	@Test
	void removedMemberLosesTheirHospital() throws Exception {
		signIn(hospitalStaff("hs"));
		String body = mvc.perform(addMember(colombo, "hs@example.com"))
				.andReturn().getResponse().getContentAsString();
		String userId = JsonPath.read(body, "$.id");

		mvc.perform(delete("/api/v1/hospitals/{id}/members/{userId}", colombo, userId).with(platformAdmin("pa")))
				.andExpect(status().isNoContent());
		mvc.perform(get("/api/v1/me").with(hospitalStaff("hs")))
				.andExpect(jsonPath("$.hospitalId").doesNotExist());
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
					.content("{\"email\": \"hs@example.com\"}"))
					.andExpect(status().isForbidden());
		}
	}

	private void signIn(RequestPostProcessor user) throws Exception {
		mvc.perform(get("/api/v1/me").with(user)).andExpect(status().isOk());
	}

	private static RequestBuilder addMember(String hospitalId, String email) {
		return post("/api/v1/hospitals/{id}/members", hospitalId).with(platformAdmin("pa"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\": \"" + email + "\"}");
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
