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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;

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

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class DonorResponseTest {

	private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Colombo"));

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	private String requestId;

	private String nimalsMatch;

	@BeforeEach
	void setUp() throws Exception {
		jdbc.execute("TRUNCATE hospital, app_user CASCADE");
		link(mvc, hospitalStaff("staff"), createHospital(mvc, "Colombo General", "COLOMBO"));
		saveDonorProfile(mvc, donor("nimal"), "O_NEG", "COLOMBO", TODAY.minusYears(30), null, true);
		saveDonorProfile(mvc, donor("kamala"), "O_NEG", "COLOMBO", TODAY.minusYears(30), null, true);
		requestId = JsonPath.read(mvc.perform(create(hospitalStaff("staff"), "O_NEG", 1, "URGENT", TODAY, null))
				.andReturn().getResponse().getContentAsString(), "$.id");
		nimalsMatch = matchIdOf(donor("nimal"));
	}

	@Test
	void donorAcceptsTheirMatch() throws Exception {
		mvc.perform(post("/api/v1/donors/me/matches/{id}/accept", nimalsMatch).with(donor("nimal")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(nimalsMatch))
				.andExpect(jsonPath("$.status").value("ACCEPTED"))
				.andExpect(jsonPath("$.requestStatus").value("OPEN"));

		Map<String, Object> row = jdbc.queryForMap(
				"SELECT status, responded_at FROM request_match WHERE id = ?::uuid", nimalsMatch);
		assertThat(row.get("status")).isEqualTo("ACCEPTED");
		assertThat(row.get("responded_at")).isNotNull();
	}

	@Test
	void donorDeclinesTheirMatch() throws Exception {
		mvc.perform(post("/api/v1/donors/me/matches/{id}/decline", nimalsMatch).with(donor("nimal")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("DECLINED"));
	}

	@Test
	void aMatchIsAnsweredOnlyOnce() throws Exception {
		mvc.perform(post("/api/v1/donors/me/matches/{id}/decline", nimalsMatch).with(donor("nimal")));

		mvc.perform(post("/api/v1/donors/me/matches/{id}/accept", nimalsMatch).with(donor("nimal")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("You have already answered this request."));
	}

	@Test
	void donorCannotAnswerAnotherDonorsMatch() throws Exception {
		mvc.perform(post("/api/v1/donors/me/matches/{id}/accept", nimalsMatch).with(donor("kamala")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Match not found."));
		mvc.perform(post("/api/v1/donors/me/matches/{id}/accept", nimalsMatch).with(donor("no-profile")))
				.andExpect(status().isNotFound());

		assertThat(jdbc.queryForObject("SELECT status FROM request_match WHERE id = ?::uuid", String.class,
				nimalsMatch)).isEqualTo("PENDING");
	}

	@Test
	void closedRequestCannotBeAnswered() throws Exception {
		jdbc.update("UPDATE blood_request SET status = 'CANCELLED' WHERE id = ?::uuid", requestId);

		mvc.perform(post("/api/v1/donors/me/matches/{id}/accept", nimalsMatch).with(donor("nimal")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("This request is no longer open."));
	}

	@Test
	void overdueRequestExpiresBeforeItCanBeAnswered() throws Exception {
		jdbc.update("UPDATE blood_request SET needed_by = ? WHERE id = ?::uuid", TODAY.minusDays(1), requestId);

		mvc.perform(post("/api/v1/donors/me/matches/{id}/accept", nimalsMatch).with(donor("nimal")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("This request is no longer open."));
	}

	@Test
	void donorWhoGaveBloodSinceBeingMatchedCanOnlyDecline() throws Exception {
		jdbc.update("UPDATE donor_profile SET last_donation_date = ? WHERE user_id = "
				+ "(SELECT id FROM app_user WHERE iam_subject = 'nimal')", TODAY.minusDays(3));

		mvc.perform(post("/api/v1/donors/me/matches/{id}/accept", nimalsMatch).with(donor("nimal")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail")
						.value("You gave blood less than 4 months ago, so you can't accept requests yet."));
		mvc.perform(post("/api/v1/donors/me/matches/{id}/decline", nimalsMatch).with(donor("nimal")))
				.andExpect(status().isOk());
	}

	@Test
	void onlyDonorsAnswerMatches() throws Exception {
		for (RequestPostProcessor user : new RequestPostProcessor[] { hospitalStaff("staff"), hospitalAdmin("admin"),
				platformAdmin("pa") }) {
			mvc.perform(post("/api/v1/donors/me/matches/{id}/accept", nimalsMatch).with(user))
					.andExpect(status().isForbidden());
		}
	}

	private String matchIdOf(RequestPostProcessor donor) throws Exception {
		return JsonPath.read(mvc.perform(get("/api/v1/donors/me/matches").with(donor))
				.andReturn().getResponse().getContentAsString(), "$[0].id");
	}

}
