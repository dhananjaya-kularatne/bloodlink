package com.bloodlink.request;

import static com.bloodlink.TestApi.createHospital;
import static com.bloodlink.TestApi.link;
import static com.bloodlink.TestApi.saveDonorProfile;
import static com.bloodlink.TestTokens.donor;
import static com.bloodlink.TestTokens.hospitalAdmin;
import static com.bloodlink.TestTokens.hospitalStaff;
import static com.bloodlink.TestTokens.platformAdmin;
import static com.bloodlink.request.BloodRequestTest.create;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class DonorMatchesTest {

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
		saveDonorProfile(mvc, donor("nimal"), "O_NEG", "COLOMBO", AGED_30, null, true);
		saveDonorProfile(mvc, donor("kamala"), "O_NEG", "COLOMBO", AGED_30, null, true);
		saveDonorProfile(mvc, donor("far-away"), "O_NEG", "JAFFNA", AGED_30, null, true);
	}

	@Test
	void donorSeesOnlyWhatTheyNeedToDecide() throws Exception {
		mvc.perform(create(hospitalStaff("staff"), "A_POS", 3, "URGENT", TODAY.plusDays(1), "Ward 7, patient X"));

		mvc.perform(get("/api/v1/donors/me/matches").with(donor("nimal")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id").exists())
				.andExpect(jsonPath("$[0].hospitalName").value("Colombo General"))
				.andExpect(jsonPath("$[0].district").value("COLOMBO"))
				.andExpect(jsonPath("$[0].bloodGroup").value("A_POS"))
				.andExpect(jsonPath("$[0].urgency").value("URGENT"))
				.andExpect(jsonPath("$[0].neededBy").value(TODAY.plusDays(1).toString()))
				.andExpect(jsonPath("$[0].status").value("PENDING"))
				.andExpect(jsonPath("$[0].matchedAt").exists())
				.andExpect(jsonPath("$[0].notes").doesNotExist())
				.andExpect(jsonPath("$[0].unitsNeeded").doesNotExist())
				.andExpect(jsonPath("$[0].matchedDonors").doesNotExist());
	}

	@Test
	void eachDonorSeesOnlyTheirOwnMatches() throws Exception {
		mvc.perform(create(hospitalStaff("staff"), "O_NEG", 1, "NORMAL", TODAY, null));
		mvc.perform(create(hospitalStaff("staff"), "B_POS", 1, "URGENT", TODAY, null));
		jdbc.update("UPDATE donor_profile SET available = false "
				+ "WHERE user_id = (SELECT id FROM app_user WHERE iam_subject = 'kamala')");
		mvc.perform(create(hospitalStaff("staff"), "AB_POS", 1, "NORMAL", TODAY, null));

		mvc.perform(get("/api/v1/donors/me/matches").with(donor("nimal")))
				.andExpect(jsonPath("$", hasSize(3)))
				.andExpect(jsonPath("$[0].bloodGroup").value("B_POS"));
		mvc.perform(get("/api/v1/donors/me/matches").with(donor("kamala")))
				.andExpect(jsonPath("$", hasSize(2)));
		mvc.perform(get("/api/v1/donors/me/matches").with(donor("far-away")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void unansweredThenUrgentThenEarliestComeFirst() throws Exception {
		mvc.perform(create(hospitalStaff("staff"), "A_POS", 1, "NORMAL", TODAY.plusDays(5), null));
		mvc.perform(create(hospitalStaff("staff"), "B_POS", 1, "NORMAL", TODAY.plusDays(1), null));
		mvc.perform(create(hospitalStaff("staff"), "AB_POS", 1, "URGENT", TODAY.plusDays(7), null));
		mvc.perform(create(hospitalStaff("staff"), "O_POS", 1, "URGENT", TODAY.plusDays(2), null));
		String closed = JsonPath.read(mvc.perform(create(hospitalStaff("staff"), "A_NEG", 1, "URGENT", TODAY, null))
				.andReturn().getResponse().getContentAsString(), "$.id");
		answer("O_POS", "accept");
		mvc.perform(post("/api/v1/requests/{id}/fulfil", closed).with(hospitalStaff("staff")))
				.andExpect(status().isOk());

		mvc.perform(get("/api/v1/donors/me/matches").with(donor("nimal")))
				.andExpect(jsonPath("$[*].bloodGroup").value(contains("AB_POS", "B_POS", "A_POS", "O_POS", "A_NEG")));
	}

	@Test
	void donorWithoutAProfileHasNoMatches() throws Exception {
		mvc.perform(get("/api/v1/donors/me/matches").with(donor("brand-new")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void onlyDonorsHaveMatches() throws Exception {
		mvc.perform(get("/api/v1/donors/me/matches").with(hospitalStaff("staff"))).andExpect(status().isForbidden());
		mvc.perform(get("/api/v1/donors/me/matches").with(hospitalAdmin("admin"))).andExpect(status().isForbidden());
		mvc.perform(get("/api/v1/donors/me/matches").with(platformAdmin("pa"))).andExpect(status().isForbidden());
	}

	private void answer(String bloodGroup, String action) throws Exception {
		List<String> ids = JsonPath.read(mvc.perform(get("/api/v1/donors/me/matches").with(donor("nimal")))
				.andReturn().getResponse().getContentAsString(), "$[?(@.bloodGroup == '" + bloodGroup + "')].id");
		mvc.perform(post("/api/v1/donors/me/matches/{id}/" + action, ids.get(0)).with(donor("nimal")))
				.andExpect(status().isOk());
	}

}
