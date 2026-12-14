package com.bloodlink.matching;

import static com.bloodlink.TestApi.createHospital;
import static com.bloodlink.TestApi.link;
import static com.bloodlink.TestApi.saveDonorProfile;
import static com.bloodlink.TestTokens.donor;
import static com.bloodlink.TestTokens.hospitalAdmin;
import static com.bloodlink.TestTokens.hospitalStaff;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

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

/** Donors who join or come back are matched to requests that were posted before them. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class RematchTest {

	private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Colombo"));

	private static final LocalDate AGED_30 = TODAY.minusYears(30);

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@BeforeEach
	void setUp() throws Exception {
		jdbc.execute("TRUNCATE hospital, app_user CASCADE");
		link(mvc, hospitalStaff("staff"), createHospital(mvc, "Colombo General", "COLOMBO"));
		link(mvc, hospitalAdmin("admin"), createHospital(mvc, "Colombo South", "COLOMBO"));
		link(mvc, hospitalStaff("gampaha"), createHospital(mvc, "Gampaha Base", "GAMPAHA"));
	}

	@Test
	void aNewDonorIsMatchedToRequestsAlreadyOpen() throws Exception {
		String requestId = postRequest("staff", "O_POS");

		saveDonorProfile(mvc, donor("nimal"), "O_NEG", "COLOMBO", AGED_30, null, true);

		mvc.perform(get("/api/v1/donors/me/matches").with(donor("nimal")))
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].status").value("PENDING"));
		mvc.perform(get("/api/v1/requests/{id}", requestId).with(hospitalStaff("staff")))
				.andExpect(jsonPath("$.matchedDonors").value(1));
	}

	@Test
	void becomingAvailableMatchesTheDonor() throws Exception {
		postRequest("staff", "A_POS");
		saveDonorProfile(mvc, donor("nimal"), "A_POS", "COLOMBO", AGED_30, null, false);
		assertThat(matchedHospitals("nimal")).isEmpty();

		mvc.perform(put("/api/v1/donors/me/availability").with(donor("nimal"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"available\": true}"))
				.andExpect(status().isOk());

		assertThat(matchedHospitals("nimal")).containsExactly("Colombo General");
	}

	@Test
	void onlyRequestsThatFitTheDonorAreMatched() throws Exception {
		postRequest("staff", "AB_POS");
		postRequest("staff", "O_POS");
		postRequest("gampaha", "A_POS");
		String fulfilled = postRequest("staff", "A_POS");
		mvc.perform(post("/api/v1/requests/{id}/fulfil", fulfilled).with(hospitalStaff("staff")))
				.andExpect(status().isOk());
		String overdue = postRequest("staff", "A_NEG");
		jdbc.update("UPDATE blood_request SET needed_by = ? WHERE id = ?::uuid", TODAY.minusDays(1), overdue);
		postRequest("admin", "A_POS");
		jdbc.update("UPDATE hospital SET active = false WHERE name = 'Colombo South'");

		saveDonorProfile(mvc, donor("nimal"), "A_NEG", "COLOMBO", AGED_30, null, true);

		// Not O+ (wrong group), Gampaha, fulfilled, overdue or a deactivated hospital's request.
		mvc.perform(get("/api/v1/donors/me/matches").with(donor("nimal")))
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].bloodGroup").value("AB_POS"));
	}

	@Test
	void savingAgainKeepsExistingAnswers() throws Exception {
		postRequest("staff", "O_NEG");
		saveDonorProfile(mvc, donor("nimal"), "O_NEG", "COLOMBO", AGED_30, null, true);
		String matchId = JsonPath.read(mvc.perform(get("/api/v1/donors/me/matches").with(donor("nimal")))
				.andReturn().getResponse().getContentAsString(), "$[0].id");
		mvc.perform(post("/api/v1/donors/me/matches/{id}/decline", matchId).with(donor("nimal")))
				.andExpect(status().isOk());

		saveDonorProfile(mvc, donor("nimal"), "O_NEG", "COLOMBO", AGED_30, null, true);

		mvc.perform(get("/api/v1/donors/me/matches").with(donor("nimal")))
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].status").value("DECLINED"));
	}

	@Test
	void aDonorWhoMustStillWaitIsNotMatched() throws Exception {
		postRequest("staff", "O_NEG");

		saveDonorProfile(mvc, donor("nimal"), "O_NEG", "COLOMBO", AGED_30, TODAY.minusMonths(2), true);
		saveDonorProfile(mvc, donor("teen"), "O_NEG", "COLOMBO", TODAY.minusYears(17), null, true);

		assertThat(matchedHospitals("nimal")).isEmpty();
		assertThat(matchedHospitals("teen")).isEmpty();
	}

	private String postRequest(String staff, String bloodGroup) throws Exception {
		var user = staff.equals("admin") ? hospitalAdmin(staff) : hospitalStaff(staff);
		return JsonPath.read(mvc.perform(post("/api/v1/requests").with(user)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"bloodGroup": "%s", "unitsNeeded": 1, "urgency": "NORMAL", "neededBy": "%s"}
						""".formatted(bloodGroup, TODAY)))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString(), "$.id");
	}

	private List<String> matchedHospitals(String donorName) throws Exception {
		return JsonPath.read(mvc.perform(get("/api/v1/donors/me/matches").with(donor(donorName)))
				.andReturn().getResponse().getContentAsString(), "$[*].hospitalName");
	}

}
