package com.bloodlink.matching;

import static com.bloodlink.TestApi.createHospital;
import static com.bloodlink.TestApi.link;
import static com.bloodlink.TestApi.saveDonorProfile;
import static com.bloodlink.TestTokens.donor;
import static com.bloodlink.TestTokens.hospitalStaff;
import static com.bloodlink.TestTokens.platformAdmin;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import com.bloodlink.TestApi;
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

/** Each test sets up donors who differ in one rule, posts a request and checks who was matched. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class DonorMatchingTest {

	private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Colombo"));

	private static final LocalDate AGED_30 = TODAY.minusYears(30);

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	private String hospitalId;

	@BeforeEach
	void setUp() throws Exception {
		jdbc.execute("TRUNCATE hospital, app_user CASCADE");
		hospitalId = createHospital(mvc, "Colombo General", "COLOMBO");
		link(mvc, hospitalStaff("staff"), hospitalId);
	}

	@Test
	void matchesOnlyCompatibleBloodGroups() throws Exception {
		for (String group : List.of("O_NEG", "O_POS", "A_NEG", "A_POS", "B_NEG", "B_POS", "AB_NEG", "AB_POS")) {
			saveDonorProfile(mvc, donor("donor-" + group), group, "COLOMBO", AGED_30, null, true);
		}

		String requestId = postRequest("A_POS", 4);

		assertThat(matchedDonors(requestId))
				.containsExactlyInAnyOrder("donor-O_NEG", "donor-O_POS", "donor-A_NEG", "donor-A_POS");
	}

	@Test
	void matchesOnlyDonorsInTheHospitalsDistrict() throws Exception {
		saveDonorProfile(mvc, donor("in-colombo"), "O_NEG", "COLOMBO", AGED_30, null, true);
		saveDonorProfile(mvc, donor("in-gampaha"), "O_NEG", "GAMPAHA", AGED_30, null, true);

		assertThat(matchedDonors(postRequest("O_NEG", 1))).containsExactly("in-colombo");
	}

	@Test
	void skipsDonorsWhoAreNotAvailable() throws Exception {
		saveDonorProfile(mvc, donor("available"), "B_POS", "COLOMBO", AGED_30, null, true);
		saveDonorProfile(mvc, donor("away"), "B_POS", "COLOMBO", AGED_30, null, false);

		assertThat(matchedDonors(postRequest("B_POS", 1))).containsExactly("available");
	}

	@Test
	void needsFourMonthsSinceTheLastDonation() throws Exception {
		saveDonorProfile(mvc, donor("never-donated"), "O_POS", "COLOMBO", AGED_30, null, true);
		saveDonorProfile(mvc, donor("exactly-four-months"), "O_POS", "COLOMBO", AGED_30, TODAY.minusMonths(4), true);
		saveDonorProfile(mvc, donor("one-day-short"), "O_POS", "COLOMBO", AGED_30,
				TODAY.minusMonths(4).plusDays(1), true);
		saveDonorProfile(mvc, donor("donated-today"), "O_POS", "COLOMBO", AGED_30, TODAY, true);

		assertThat(matchedDonors(postRequest("O_POS", 2)))
				.containsExactlyInAnyOrder("never-donated", "exactly-four-months");
	}

	@Test
	void matchesDonorsAgedEighteenToSixty() throws Exception {
		saveDonorProfile(mvc, donor("eighteen-today"), "A_NEG", "COLOMBO", TODAY.minusYears(18), null, true);
		saveDonorProfile(mvc, donor("eighteen-tomorrow"), "A_NEG", "COLOMBO", TODAY.minusYears(18).plusDays(1),
				null, true);
		saveDonorProfile(mvc, donor("last-day-of-sixty"), "A_NEG", "COLOMBO", TODAY.minusYears(61).plusDays(1),
				null, true);
		saveDonorProfile(mvc, donor("sixty-one-today"), "A_NEG", "COLOMBO", TODAY.minusYears(61), null, true);

		assertThat(matchedDonors(postRequest("A_NEG", 1)))
				.containsExactlyInAnyOrder("eighteen-today", "last-day-of-sixty");
	}

	@Test
	void skipsDonorsWhoWorkForAHospital() throws Exception {
		saveDonorProfile(mvc, donor("donor"), "O_NEG", "COLOMBO", AGED_30, null, true);
		saveDonorProfile(mvc, donor("nurse"), "O_NEG", "COLOMBO", AGED_30, null, true);
		addAsStaff("nurse");

		assertThat(matchedDonors(postRequest("O_NEG", 1))).containsExactly("donor");
	}

	@Test
	void joiningAHospitalWithdrawsMatchesAndLeavingBringsThemBack() throws Exception {
		saveDonorProfile(mvc, donor("nurse"), "O_NEG", "COLOMBO", AGED_30, null, true);
		String requestId = postRequest("O_NEG", 1);
		assertThat(matchedDonors(requestId)).containsExactly("nurse");

		String nurseId = addAsStaff("nurse");
		assertThat(matchedDonors(requestId)).isEmpty();

		mvc.perform(delete("/api/v1/hospitals/{id}/members/{userId}", hospitalId, nurseId).with(platformAdmin("pa")))
				.andExpect(status().isNoContent());
		assertThat(matchedDonors(requestId)).containsExactly("nurse");
	}

	@Test
	void roleGivenInTheChoreoConsoleAlsoWithdrawsMatches() throws Exception {
		saveDonorProfile(mvc, donor("nurse"), "O_NEG", "COLOMBO", AGED_30, null, true);
		String requestId = postRequest("O_NEG", 1);

		mvc.perform(get("/api/v1/me").with(hospitalStaff("nurse"))).andExpect(status().isOk());

		assertThat(matchedDonors(requestId)).isEmpty();
	}

	@Test
	void everyMatchStartsPending() throws Exception {
		saveDonorProfile(mvc, donor("one"), "AB_NEG", "COLOMBO", AGED_30, null, true);
		saveDonorProfile(mvc, donor("two"), "O_NEG", "COLOMBO", AGED_30, null, true);

		String requestId = postRequest("AB_NEG", 1);

		List<Map<String, Object>> rows = jdbc.queryForList(
				"SELECT status, responded_at FROM request_match WHERE request_id = ?::uuid", requestId);
		assertThat(rows).hasSize(2).allSatisfy(row -> {
			assertThat(row.get("status")).isEqualTo("PENDING");
			assertThat(row.get("responded_at")).isNull();
		});
	}

	@Test
	void hospitalSeesHowManyDonorsWereMatched() throws Exception {
		saveDonorProfile(mvc, donor("one"), "O_NEG", "COLOMBO", AGED_30, null, true);
		saveDonorProfile(mvc, donor("two"), "O_NEG", "COLOMBO", AGED_30, null, true);

		String bothMatched = postRequest("O_NEG", 2);
		jdbc.update("UPDATE donor_profile SET available = false");
		String noneMatched = postRequest("O_NEG", 1);

		mvc.perform(get("/api/v1/requests/{id}", bothMatched).with(hospitalStaff("staff")))
				.andExpect(jsonPath("$.matchedDonors").value(2));
		mvc.perform(get("/api/v1/requests").with(hospitalStaff("staff")))
				.andExpect(jsonPath("$[0].id").value(noneMatched))
				.andExpect(jsonPath("$[0].matchedDonors").value(0))
				.andExpect(jsonPath("$[1].id").value(bothMatched))
				.andExpect(jsonPath("$[1].matchedDonors").value(2));
	}

	@Test
	void requestIsSavedEvenWithNoDonorsToMatch() throws Exception {
		String body = mvc.perform(post("/api/v1/requests").with(hospitalStaff("staff"))
				.contentType(MediaType.APPLICATION_JSON)
				.content(requestJson("O_NEG", 1)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.matchedDonors").value(0))
				.andReturn().getResponse().getContentAsString();

		mvc.perform(get("/api/v1/requests/{id}", (String) JsonPath.read(body, "$.id")).with(hospitalStaff("staff")))
				.andExpect(status().isOk());
	}

	private String addAsStaff(String subject) throws Exception {
		String body = mvc.perform(post("/api/v1/hospitals/{id}/members", hospitalId).with(platformAdmin("pa"))
				.contentType(MediaType.APPLICATION_JSON)
				.content(TestApi.memberJson(subject + "@example.com", "hospital_staff")))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		return JsonPath.read(body, "$.id");
	}

	private String postRequest(String bloodGroup, int units) throws Exception {
		String body = mvc.perform(post("/api/v1/requests").with(hospitalStaff("staff"))
				.contentType(MediaType.APPLICATION_JSON)
				.content(requestJson(bloodGroup, units)))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		return JsonPath.read(body, "$.id");
	}

	private static String requestJson(String bloodGroup, int units) {
		return """
				{"bloodGroup": "%s", "unitsNeeded": %d, "urgency": "URGENT", "neededBy": "%s"}
				""".formatted(bloodGroup, units, TODAY.plusDays(1));
	}

	// The test tokens use the subject as the user's sign-in ID, so names here are the donors' subjects.
	private List<String> matchedDonors(String requestId) {
		return jdbc.queryForList("""
				SELECT u.iam_subject FROM request_match m
				JOIN donor_profile p ON p.id = m.donor_id
				JOIN app_user u ON u.id = p.user_id
				WHERE m.request_id = ?::uuid
				""", String.class, requestId);
	}

}
