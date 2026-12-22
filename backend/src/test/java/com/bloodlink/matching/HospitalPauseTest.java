package com.bloodlink.matching;

import static com.bloodlink.TestApi.createHospital;
import static com.bloodlink.TestApi.link;
import static com.bloodlink.TestApi.saveDonorProfile;
import static com.bloodlink.TestTokens.donor;
import static com.bloodlink.TestTokens.hospitalStaff;
import static com.bloodlink.TestTokens.platformAdmin;
import static com.bloodlink.request.BloodRequestTest.create;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.ZoneId;

import com.bloodlink.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** A deactivated hospital's open requests stop reaching donors until it is activated again. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class HospitalPauseTest {

	private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Colombo"));

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	private String hospitalId;

	private String requestId;

	@BeforeEach
	void setUp() throws Exception {
		jdbc.execute("TRUNCATE hospital, app_user CASCADE");
		hospitalId = createHospital(mvc, "Colombo General", "COLOMBO");
		link(mvc, hospitalStaff("staff"), hospitalId);
		saveDonorProfile(mvc, donor("nimal"), "O_NEG", "COLOMBO", TODAY.minusYears(30), null, true);
		saveDonorProfile(mvc, donor("kamala"), "O_NEG", "COLOMBO", TODAY.minusYears(30), null, true);
		requestId = JsonPath.read(mvc.perform(create(hospitalStaff("staff"), "O_NEG", 2, "URGENT", TODAY.plusDays(3), null))
				.andReturn().getResponse().getContentAsString(), "$.id");
	}

	@Test
	void deactivatingWithdrawsUnansweredMatchesAndActivatingBringsThemBack() throws Exception {
		String nimalsMatch = JsonPath.read(mvc.perform(get("/api/v1/donors/me/matches").with(donor("nimal")))
				.andReturn().getResponse().getContentAsString(), "$[0].id");
		mvc.perform(post("/api/v1/donors/me/matches/{id}/accept", nimalsMatch).with(donor("nimal")))
				.andExpect(status().isOk());

		setActive(false);
		// Nimal already said yes, so the hospital may still need them; Kamala's open invitation is withdrawn.
		mvc.perform(get("/api/v1/donors/me/matches").with(donor("nimal"))).andExpect(jsonPath("$", hasSize(1)));
		mvc.perform(get("/api/v1/donors/me/matches").with(donor("kamala"))).andExpect(jsonPath("$", hasSize(0)));

		// A donor who signs up meanwhile isn't matched to the paused request.
		saveDonorProfile(mvc, donor("ruwan"), "O_NEG", "COLOMBO", TODAY.minusYears(25), null, true);
		mvc.perform(get("/api/v1/donors/me/matches").with(donor("ruwan"))).andExpect(jsonPath("$", hasSize(0)));

		setActive(true);
		mvc.perform(get("/api/v1/donors/me/matches").with(donor("kamala"))).andExpect(jsonPath("$", hasSize(1)));
		mvc.perform(get("/api/v1/donors/me/matches").with(donor("ruwan"))).andExpect(jsonPath("$", hasSize(1)));
		mvc.perform(get("/api/v1/requests/{id}", requestId).with(hospitalStaff("staff")))
				.andExpect(jsonPath("$.matchedDonors").value(3));
	}

	private void setActive(boolean active) throws Exception {
		mvc.perform(post("/api/v1/hospitals/{id}/" + (active ? "activate" : "deactivate"), hospitalId)
				.with(platformAdmin("pa")))
				.andExpect(status().isOk());
	}

}
