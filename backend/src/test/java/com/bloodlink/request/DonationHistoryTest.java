package com.bloodlink.request;

import static com.bloodlink.TestApi.createHospital;
import static com.bloodlink.TestApi.link;
import static com.bloodlink.TestApi.saveDonorProfile;
import static com.bloodlink.TestTokens.donor;
import static com.bloodlink.TestTokens.hospitalStaff;
import static com.bloodlink.request.BloodRequestTest.create;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class DonationHistoryTest {

	private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Colombo"));

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@BeforeEach
	void setUp() throws Exception {
		jdbc.execute("TRUNCATE hospital, app_user CASCADE");
		link(mvc, hospitalStaff("staff"), createHospital(mvc, "Colombo General", "COLOMBO"));
		saveDonorProfile(mvc, donor("nimal"), "O_NEG", "COLOMBO", TODAY.minusYears(30), null, true);
		saveDonorProfile(mvc, donor("kamala"), "O_NEG", "COLOMBO", TODAY.minusYears(30), null, true);
	}

	@Test
	void aNewDonorHasNoDonations() throws Exception {
		mvc.perform(get("/api/v1/donors/me/donations").with(donor("nimal")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void showsOnlyConfirmedDonationsNewestFirst() throws Exception {
		String first = newRequest();
		String firstMatch = acceptLatest("nimal");
		markDonated(first, firstMatch);
		// Move the first donation back five months so Nimal can be matched again.
		jdbc.update("UPDATE request_match SET donated_on = ? WHERE id = ?::uuid", TODAY.minusMonths(5), firstMatch);
		jdbc.update("UPDATE donor_profile SET last_donation_date = ?", TODAY.minusMonths(5));
		String second = newRequest();
		markDonated(second, acceptLatest("nimal"));

		mvc.perform(get("/api/v1/donors/me/donations").with(donor("nimal")))
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[0].donatedOn").value(TODAY.toString()))
				.andExpect(jsonPath("$[0].hospitalName").value("Colombo General"))
				.andExpect(jsonPath("$[0].district").value("COLOMBO"))
				.andExpect(jsonPath("$[1].donatedOn").value(TODAY.minusMonths(5).toString()))
				.andExpect(jsonPath("$[1].id").value(firstMatch));
	}

	@Test
	void acceptedButNotDonatedIsNotHistory() throws Exception {
		newRequest();
		acceptLatest("nimal");

		mvc.perform(get("/api/v1/donors/me/donations").with(donor("nimal")))
				.andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void donorsSeeOnlyTheirOwnDonations() throws Exception {
		String request = newRequest();
		markDonated(request, acceptLatest("nimal"));

		mvc.perform(get("/api/v1/donors/me/donations").with(donor("kamala")))
				.andExpect(jsonPath("$", hasSize(0)));
		mvc.perform(get("/api/v1/donors/me/donations").with(hospitalStaff("staff")))
				.andExpect(status().isForbidden());
	}

	@Test
	void donorCannotMoveARecordedDonationBack() throws Exception {
		String request = newRequest();
		markDonated(request, acceptLatest("nimal"));

		for (String earlier : new String[] { "null", "\"" + TODAY.minusMonths(5) + "\"" }) {
			mvc.perform(saveProfile("nimal", earlier))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.startsWith(
							"A hospital recorded your donation on")));
		}
		mvc.perform(saveProfile("nimal", "\"" + TODAY + "\"")).andExpect(status().isOk());
	}

	private RequestBuilder saveProfile(String donorName, String lastDonation) {
		return put("/api/v1/donors/me").with(donor(donorName))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"bloodGroup": "O_NEG", "district": "COLOMBO", "phone": "0771234567",
						 "dateOfBirth": "%s", "lastDonationDate": %s, "available": true}
						""".formatted(TODAY.minusYears(30), lastDonation));
	}

	private String newRequest() throws Exception {
		return JsonPath.read(mvc.perform(create(hospitalStaff("staff"), "O_NEG", 1, "NORMAL", TODAY, null))
				.andReturn().getResponse().getContentAsString(), "$.id");
	}

	private String acceptLatest(String donorName) throws Exception {
		String matchId = JsonPath.read(mvc.perform(get("/api/v1/donors/me/matches").with(donor(donorName)))
				.andReturn().getResponse().getContentAsString(), "$[0].id");
		mvc.perform(post("/api/v1/donors/me/matches/{id}/accept", matchId).with(donor(donorName)))
				.andExpect(status().isOk());
		return matchId;
	}

	private void markDonated(String requestId, String matchId) throws Exception {
		mvc.perform(post("/api/v1/requests/{id}/matches/{matchId}/donated", requestId, matchId)
				.with(hospitalStaff("staff")))
				.andExpect(status().isOk());
	}

}
