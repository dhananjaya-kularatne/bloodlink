package com.bloodlink.hospital;

import static com.bloodlink.TestTokens.donor;
import static com.bloodlink.TestTokens.hospitalAdmin;
import static com.bloodlink.TestTokens.hospitalStaff;
import static com.bloodlink.TestTokens.platformAdmin;
import static org.hamcrest.Matchers.contains;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class HospitalControllerTest {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@BeforeEach
	void emptyTables() {
		jdbc.execute("TRUNCATE hospital, app_user CASCADE");
	}

	@Test
	void platformAdminAddsActiveHospital() throws Exception {
		mvc.perform(post("/api/v1/hospitals").with(platformAdmin("pa"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \"  Colombo General  \", \"district\": \"COLOMBO\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNotEmpty())
				.andExpect(jsonPath("$.name").value("Colombo General"))
				.andExpect(jsonPath("$.district").value("COLOMBO"))
				.andExpect(jsonPath("$.active").value(true));
	}

	@Test
	void listIsSortedByName() throws Exception {
		create("Kandy Teaching", "KANDY");
		create("Base Hospital Ampara", "AMPARA");

		mvc.perform(get("/api/v1/hospitals").with(platformAdmin("pa")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].name", contains("Base Hospital Ampara", "Kandy Teaching")));
	}

	@Test
	void missingFieldsAreListed() throws Exception {
		mvc.perform(post("/api/v1/hospitals").with(platformAdmin("pa"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \" \"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Some fields are missing or invalid."))
				.andExpect(jsonPath("$.errors.name").exists())
				.andExpect(jsonPath("$.errors.district").exists());
	}

	@Test
	void unknownDistrictIsRejected() throws Exception {
		mvc.perform(post("/api/v1/hospitals").with(platformAdmin("pa"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \"Somewhere\", \"district\": \"ATLANTIS\"}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void duplicateNameIsAConflict() throws Exception {
		create("Colombo General", "COLOMBO");

		mvc.perform(post("/api/v1/hospitals").with(platformAdmin("pa"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \"colombo general\", \"district\": \"GAMPAHA\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("A hospital with this name already exists."));
	}

	@Test
	void platformAdminDeactivatesAndActivates() throws Exception {
		String id = create("Galle Teaching", "GALLE");

		mvc.perform(post("/api/v1/hospitals/{id}/deactivate", id).with(platformAdmin("pa")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.active").value(false));
		mvc.perform(post("/api/v1/hospitals/{id}/activate", id).with(platformAdmin("pa")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.active").value(true));
	}

	@Test
	void unknownHospitalIs404() throws Exception {
		mvc.perform(post("/api/v1/hospitals/{id}/deactivate", UUID.randomUUID()).with(platformAdmin("pa")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Hospital not found."));
	}

	@Test
	void otherRolesCannotManageHospitals() throws Exception {
		String id = create("Matara General", "MATARA");
		for (RequestPostProcessor user : new RequestPostProcessor[] { hospitalAdmin("ha"), hospitalStaff("hs"),
				donor("d") }) {
			mvc.perform(get("/api/v1/hospitals").with(user)).andExpect(status().isForbidden());
			mvc.perform(post("/api/v1/hospitals").with(user)
					.contentType(MediaType.APPLICATION_JSON)
					.content("{\"name\": \"Fake\", \"district\": \"COLOMBO\"}"))
					.andExpect(status().isForbidden());
			mvc.perform(post("/api/v1/hospitals/{id}/deactivate", id).with(user))
					.andExpect(status().isForbidden());
		}
	}

	@Test
	void signInIsRequired() throws Exception {
		mvc.perform(get("/api/v1/hospitals")).andExpect(status().isUnauthorized());
	}

	private String create(String name, String district) throws Exception {
		String body = mvc.perform(post("/api/v1/hospitals").with(platformAdmin("pa"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \"" + name + "\", \"district\": \"" + district + "\"}"))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		return JsonPath.read(body, "$.id");
	}

}
