package com.bloodlink.request;

import static com.bloodlink.TestApi.createHospital;
import static com.bloodlink.TestApi.link;
import static com.bloodlink.TestApi.saveDonorProfile;
import static com.bloodlink.TestTokens.donor;
import static com.bloodlink.TestTokens.hospitalAdmin;
import static com.bloodlink.TestTokens.hospitalStaff;
import static com.bloodlink.TestTokens.platformAdmin;
import static com.bloodlink.request.BloodRequestTest.create;
import static org.assertj.core.api.Assertions.assertThat;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** The brief's key privacy rule: a hospital never gets a donor's name or phone before that donor accepts. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class ContactRevealTest {

	private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Colombo"));

	private static final String NIMAL_PHONE = "771111111";

	private static final String KAMALA_PHONE = "772222222";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	private String requestId;

	@BeforeEach
	void setUp() throws Exception {
		jdbc.execute("TRUNCATE hospital, app_user CASCADE");
		link(mvc, hospitalStaff("staff"), createHospital(mvc, "Colombo General", "COLOMBO"));
		link(mvc, hospitalAdmin("admin"), createHospital(mvc, "Colombo South", "COLOMBO"));
		saveDonorProfile(mvc, donor("nimal"), "O_NEG", "COLOMBO", TODAY.minusYears(30), null, true, "0" + NIMAL_PHONE);
		saveDonorProfile(mvc, donor("kamala"), "O_NEG", "COLOMBO", TODAY.minusYears(30), null, true,
				"0" + KAMALA_PHONE);
		requestId = JsonPath.read(mvc.perform(create(hospitalStaff("staff"), "O_NEG", 2, "URGENT", TODAY, null))
				.andReturn().getResponse().getContentAsString(), "$.id");
	}

	@Test
	void beforeAnyAnswerTheHospitalSeesOnlyStatuses() throws Exception {
		String body = matchesAsStaff();

		assertThat(body).doesNotContain(NIMAL_PHONE, KAMALA_PHONE, "nimal", "kamala");
		mvc.perform(get("/api/v1/requests/{id}/matches", requestId).with(hospitalStaff("staff")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[0].status").value("PENDING"))
				.andExpect(jsonPath("$[0].name").doesNotExist())
				.andExpect(jsonPath("$[0].phone").doesNotExist())
				.andExpect(jsonPath("$[1].phone").doesNotExist());
	}

	@Test
	void acceptingRevealsOnlyThatDonor() throws Exception {
		answer("nimal", "accept");
		answer("kamala", "decline");

		String body = matchesAsStaff();

		assertThat(body).contains("+94" + NIMAL_PHONE).doesNotContain(KAMALA_PHONE, "kamala");
		mvc.perform(get("/api/v1/requests/{id}/matches", requestId).with(hospitalStaff("staff")))
				.andExpect(jsonPath("$[?(@.status == 'ACCEPTED')].name").value("nimal"))
				.andExpect(jsonPath("$[?(@.status == 'ACCEPTED')].phone").value("+94" + NIMAL_PHONE))
				.andExpect(jsonPath("$[?(@.status == 'ACCEPTED')].bloodGroup").value("O_NEG"))
				.andExpect(jsonPath("$[?(@.status == 'DECLINED')].respondedAt").exists());
	}

	@Test
	void otherEndpointsNeverCarryContactDetails() throws Exception {
		answer("nimal", "accept");

		for (String path : new String[] { "/api/v1/requests", "/api/v1/requests/" + requestId }) {
			String body = mvc.perform(get(path).with(hospitalStaff("staff")))
					.andReturn().getResponse().getContentAsString();
			assertThat(body).doesNotContain(NIMAL_PHONE, KAMALA_PHONE);
		}
		String otherDonorsView = mvc.perform(get("/api/v1/donors/me/matches").with(donor("kamala")))
				.andReturn().getResponse().getContentAsString();
		assertThat(otherDonorsView).doesNotContain(NIMAL_PHONE, "nimal");
	}

	@Test
	void anotherHospitalCannotSeeTheMatches() throws Exception {
		answer("nimal", "accept");

		mvc.perform(get("/api/v1/requests/{id}/matches", requestId).with(hospitalAdmin("admin")))
				.andExpect(status().isNotFound());
	}

	@Test
	void donorsAndPlatformAdminsCannotSeeTheMatches() throws Exception {
		answer("nimal", "accept");

		for (RequestPostProcessor user : new RequestPostProcessor[] { donor("nimal"), platformAdmin("pa") }) {
			mvc.perform(get("/api/v1/requests/{id}/matches", requestId).with(user))
					.andExpect(status().isForbidden());
		}
	}

	private String matchesAsStaff() throws Exception {
		return mvc.perform(get("/api/v1/requests/{id}/matches", requestId).with(hospitalStaff("staff")))
				.andReturn().getResponse().getContentAsString();
	}

	private void answer(String donorName, String action) throws Exception {
		String matchId = JsonPath.read(mvc.perform(get("/api/v1/donors/me/matches").with(donor(donorName)))
				.andReturn().getResponse().getContentAsString(), "$[0].id");
		mvc.perform(post("/api/v1/donors/me/matches/{id}/" + action, matchId).with(donor(donorName)))
				.andExpect(status().isOk());
	}

}
