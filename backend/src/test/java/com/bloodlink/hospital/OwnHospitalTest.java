package com.bloodlink.hospital;

import static com.bloodlink.TestTokens.donor;
import static com.bloodlink.TestTokens.hospitalAdmin;
import static com.bloodlink.TestTokens.hospitalStaff;
import static com.bloodlink.TestTokens.platformAdmin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
class OwnHospitalTest {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	private String colombo;

	private String kandy;

	@BeforeEach
	void setUp() throws Exception {
		jdbc.execute("TRUNCATE hospital, app_user CASCADE");
		colombo = createHospital("Colombo General", "COLOMBO");
		kandy = createHospital("Kandy Teaching", "KANDY");
		link(hospitalAdmin("colombo-admin"), colombo);
		link(hospitalStaff("colombo-staff"), colombo);
		link(hospitalAdmin("kandy-admin"), kandy);
	}

	@Test
	void staffSeeTheirOwnHospital() throws Exception {
		mvc.perform(get("/api/v1/hospitals/mine").with(hospitalStaff("colombo-staff")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(colombo))
				.andExpect(jsonPath("$.name").value("Colombo General"));
	}

	@Test
	void adminEditsOnlyTheirOwnHospital() throws Exception {
		mvc.perform(update(hospitalAdmin("colombo-admin"), "National Hospital Colombo", "COLOMBO"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(colombo))
				.andExpect(jsonPath("$.name").value("National Hospital Colombo"));

		mvc.perform(get("/api/v1/hospitals/mine").with(hospitalAdmin("kandy-admin")))
				.andExpect(jsonPath("$.name").value("Kandy Teaching"));
	}

	@Test
	void staffCannotEditTheHospital() throws Exception {
		mvc.perform(update(hospitalStaff("colombo-staff"), "Renamed", "COLOMBO"))
				.andExpect(status().isForbidden());
	}

	@Test
	void nameOfAnotherHospitalIsAConflict() throws Exception {
		mvc.perform(update(hospitalAdmin("colombo-admin"), "KANDY TEACHING", "COLOMBO"))
				.andExpect(status().isConflict());
		mvc.perform(update(hospitalAdmin("colombo-admin"), "colombo general", "COLOMBO"))
				.andExpect(status().isOk());
	}

	@Test
	void deactivatedHospitalCannotBeEdited() throws Exception {
		mvc.perform(post("/api/v1/hospitals/{id}/deactivate", colombo).with(platformAdmin("pa")));

		mvc.perform(update(hospitalAdmin("colombo-admin"), "Renamed", "COLOMBO"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.detail").value("Your hospital is deactivated. Contact the platform admin."));
	}

	@Test
	void unlinkedAccountIsToldWhy() throws Exception {
		mvc.perform(get("/api/v1/hospitals/mine").with(hospitalStaff("new-staff")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.detail")
						.value("Your account is not linked to a hospital yet. Ask your hospital admin or the platform admin to link it."));
	}

	@Test
	void donorsAndPlatformAdminsHaveNoOwnHospital() throws Exception {
		mvc.perform(get("/api/v1/hospitals/mine").with(donor("d"))).andExpect(status().isForbidden());
		mvc.perform(get("/api/v1/hospitals/mine").with(platformAdmin("pa"))).andExpect(status().isForbidden());
		mvc.perform(update(platformAdmin("pa"), "Renamed", "COLOMBO")).andExpect(status().isForbidden());
	}

	@Test
	void invalidDetailsAreRejected() throws Exception {
		mvc.perform(update(hospitalAdmin("colombo-admin"), "", "COLOMBO"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.name").exists());
	}

	private static RequestBuilder update(RequestPostProcessor user, String name, String district) {
		return put("/api/v1/hospitals/mine").with(user)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \"" + name + "\", \"district\": \"" + district + "\"}");
	}

	private void link(RequestPostProcessor user, String hospitalId) throws Exception {
		String email = JsonPath.read(mvc.perform(get("/api/v1/me").with(user))
				.andReturn().getResponse().getContentAsString(), "$.email");
		mvc.perform(post("/api/v1/hospitals/{id}/members", hospitalId).with(platformAdmin("pa"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\": \"" + email + "\"}"))
				.andExpect(status().isCreated());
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
