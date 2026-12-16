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

/** Matches follow the donor: new and returning donors are matched, ones who no longer fit are withdrawn. */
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

		setAvailable("nimal", true);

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

	@Test
	void becomingUnavailableWithdrawsUnansweredMatches() throws Exception {
		String requestId = postRequest("staff", "O_NEG");
		saveDonorProfile(mvc, donor("nimal"), "O_NEG", "COLOMBO", AGED_30, null, true);

		setAvailable("nimal", false);

		assertThat(matchedHospitals("nimal")).isEmpty();
		mvc.perform(get("/api/v1/requests/{id}", requestId).with(hospitalStaff("staff")))
				.andExpect(jsonPath("$.matchedDonors").value(0));

		setAvailable("nimal", true);
		assertThat(matchedHospitals("nimal")).containsExactly("Colombo General");
	}

	@Test
	void movingDistrictSwapsTheMatches() throws Exception {
		postRequest("staff", "O_NEG");
		postRequest("gampaha", "O_NEG");
		saveDonorProfile(mvc, donor("nimal"), "O_NEG", "COLOMBO", AGED_30, null, true);
		assertThat(matchedHospitals("nimal")).containsExactly("Colombo General");

		saveDonorProfile(mvc, donor("nimal"), "O_NEG", "GAMPAHA", AGED_30, null, true);

		assertThat(matchedHospitals("nimal")).containsExactly("Gampaha Base");
	}

	@Test
	void changingBloodGroupWithdrawsRequestsItCannotServe() throws Exception {
		postRequest("staff", "O_NEG");
		postRequest("staff", "AB_POS");
		saveDonorProfile(mvc, donor("nimal"), "O_NEG", "COLOMBO", AGED_30, null, true);

		saveDonorProfile(mvc, donor("nimal"), "A_POS", "COLOMBO", AGED_30, null, true);

		mvc.perform(get("/api/v1/donors/me/matches").with(donor("nimal")))
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].bloodGroup").value("AB_POS"));
	}

	@Test
	void aRecentDonationWithdrawsUnansweredMatches() throws Exception {
		postRequest("staff", "O_NEG");
		saveDonorProfile(mvc, donor("nimal"), "O_NEG", "COLOMBO", AGED_30, null, true);

		saveDonorProfile(mvc, donor("nimal"), "O_NEG", "COLOMBO", AGED_30, TODAY.minusMonths(1), true);

		assertThat(matchedHospitals("nimal")).isEmpty();
	}

	@Test
	void aDonationWithdrawsTheDonorsOtherUnansweredMatches() throws Exception {
		postRequest("staff", "O_NEG");
		String second = postRequest("staff", "AB_POS");
		saveDonorProfile(mvc, donor("nimal"), "O_NEG", "COLOMBO", AGED_30, null, true);
		String matchId = matchIdFor("nimal", "AB_POS");
		mvc.perform(post("/api/v1/donors/me/matches/{id}/accept", matchId).with(donor("nimal")))
				.andExpect(status().isOk());

		mvc.perform(post("/api/v1/requests/{id}/matches/{matchId}/donated", second, matchId)
				.with(hospitalStaff("staff")))
				.andExpect(status().isOk());

		mvc.perform(get("/api/v1/donors/me/matches").with(donor("nimal")))
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].status").value("DONATED"));
	}

	// A hospital never loses the contact of a donor who said yes.
	@Test
	void answeredMatchesStayWhenTheDonorStepsBack() throws Exception {
		String accepted = postRequest("staff", "O_NEG");
		saveDonorProfile(mvc, donor("nimal"), "O_NEG", "COLOMBO", AGED_30, null, true);
		answerLatest("nimal", "accept");
		postRequest("admin", "O_NEG");
		answerLatest("nimal", "decline");
		postRequest("staff", "O_POS");

		setAvailable("nimal", false);

		mvc.perform(get("/api/v1/donors/me/matches").with(donor("nimal")))
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[?(@.status == 'PENDING')]", hasSize(0)));
		mvc.perform(get("/api/v1/requests/{id}/matches", accepted).with(hospitalStaff("staff")))
				.andExpect(jsonPath("$[0].status").value("ACCEPTED"))
				.andExpect(jsonPath("$[0].name").value("nimal"));
	}

	private void setAvailable(String donorName, boolean available) throws Exception {
		mvc.perform(put("/api/v1/donors/me/availability").with(donor(donorName))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"available\": " + available + "}"))
				.andExpect(status().isOk());
	}

	private void answerLatest(String donorName, String action) throws Exception {
		String matchId = latestMatchId(donorName);
		mvc.perform(post("/api/v1/donors/me/matches/{id}/" + action, matchId).with(donor(donorName)))
				.andExpect(status().isOk());
	}

	private String latestMatchId(String donorName) throws Exception {
		return JsonPath.read(mvc.perform(get("/api/v1/donors/me/matches").with(donor(donorName)))
				.andReturn().getResponse().getContentAsString(), "$[0].id");
	}

	// Both matches are created in one save with the same time, so pick by blood group, not order.
	private String matchIdFor(String donorName, String bloodGroup) throws Exception {
		List<String> ids = JsonPath.read(mvc.perform(get("/api/v1/donors/me/matches").with(donor(donorName)))
				.andReturn().getResponse().getContentAsString(), "$[?(@.bloodGroup == '" + bloodGroup + "')].id");
		return ids.getFirst();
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
