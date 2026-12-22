package com.bloodlink.request;

import static com.bloodlink.TestApi.createHospital;
import static com.bloodlink.TestApi.link;
import static com.bloodlink.TestApi.saveDonorProfile;
import static com.bloodlink.TestTokens.donor;
import static com.bloodlink.TestTokens.hospitalAdmin;
import static com.bloodlink.TestTokens.hospitalStaff;
import static com.bloodlink.TestTokens.platformAdmin;
import static com.bloodlink.request.BloodRequestTest.create;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.ZoneId;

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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** A hospital confirming donations and closing its requests. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class RequestOutcomeTest {

	private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Colombo"));

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	private String requestId;

	private String hospitalId;

	@BeforeEach
	void setUp() throws Exception {
		jdbc.execute("TRUNCATE hospital, app_user CASCADE");
		hospitalId = createHospital(mvc, "Colombo General", "COLOMBO");
		link(mvc, hospitalStaff("staff"), hospitalId);
		link(mvc, hospitalAdmin("admin"), hospitalId);
		link(mvc, hospitalAdmin("other"), createHospital(mvc, "Colombo South", "COLOMBO"));
		saveDonorProfile(mvc, donor("nimal"), "O_NEG", "COLOMBO", TODAY.minusYears(30), null, true);
		saveDonorProfile(mvc, donor("kamala"), "O_NEG", "COLOMBO", TODAY.minusYears(30), null, true);
		requestId = newRequest();
	}

	@Test
	void markingDonatedRecordsTheDonationAndStartsTheWait() throws Exception {
		String matchId = answer("nimal", "accept");

		donated(hospitalStaff("staff"), matchId)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("DONATED"))
				.andExpect(jsonPath("$.donatedOn").value(TODAY.toString()))
				.andExpect(jsonPath("$.name").value("nimal"));
		mvc.perform(get("/api/v1/donors/me").with(donor("nimal")))
				.andExpect(jsonPath("$.lastDonationDate").value(TODAY.toString()));

		// Nimal now has to wait, so a new request reaches only Kamala.
		String next = newRequest();
		mvc.perform(get("/api/v1/requests/{id}", next).with(hospitalStaff("staff")))
				.andExpect(jsonPath("$.matchedDonors").value(1));
	}

	@Test
	void onlyAnAcceptedDonorCanBeMarkedDonated() throws Exception {
		String pending = matchIdOf("kamala");
		donated(hospitalStaff("staff"), pending)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Only a donor who accepted can be marked as donated."));

		String accepted = answer("nimal", "accept");
		donated(hospitalStaff("staff"), accepted).andExpect(status().isOk());
		donated(hospitalStaff("staff"), accepted)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("This donation is already recorded."));
	}

	@Test
	void staffCanMarkARequestFulfilledOnce() throws Exception {
		mvc.perform(post("/api/v1/requests/{id}/fulfil", requestId).with(hospitalStaff("staff")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("FULFILLED"));
		mvc.perform(post("/api/v1/requests/{id}/fulfil", requestId).with(hospitalStaff("staff")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Only an open request can be marked fulfilled."));

		mvc.perform(post("/api/v1/donors/me/matches/{id}/accept", matchIdOf("nimal")).with(donor("nimal")))
				.andExpect(status().isConflict());
	}

	@Test
	void onlyTheHospitalAdminCanCancel() throws Exception {
		String matchId = answer("nimal", "accept");

		mvc.perform(post("/api/v1/requests/{id}/cancel", requestId).with(hospitalStaff("staff")))
				.andExpect(status().isForbidden());
		mvc.perform(post("/api/v1/requests/{id}/cancel", requestId).with(hospitalAdmin("admin")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CANCELLED"));

		donated(hospitalStaff("staff"), matchId)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("This request was cancelled."));
	}

	@Test
	void aDeactivatedHospitalCanRecordDonationsButNotCloseRequests() throws Exception {
		String matchId = answer("nimal", "accept");
		mvc.perform(post("/api/v1/hospitals/{id}/deactivate", hospitalId).with(platformAdmin("pa")))
				.andExpect(status().isOk());

		for (String action : new String[] { "fulfil", "cancel" }) {
			mvc.perform(post("/api/v1/requests/{id}/" + action, requestId).with(hospitalAdmin("admin")))
					.andExpect(status().isForbidden())
					.andExpect(jsonPath("$.detail").value(
							"Your hospital is deactivated. Please contact the platform administrator."));
		}
		// The donor really gave blood, so their four-month wait must still start.
		donated(hospitalStaff("staff"), matchId).andExpect(status().isOk());
		mvc.perform(get("/api/v1/requests/{id}", requestId).with(hospitalStaff("staff")))
				.andExpect(jsonPath("$.status").value("OPEN"));
	}

	@Test
	void anAdminChangedToStaffCanNoLongerCancel() throws Exception {
		mvc.perform(post("/api/v1/hospitals/{id}/members", hospitalId).with(platformAdmin("pa"))
				.contentType(MediaType.APPLICATION_JSON)
				.content(TestApi.memberJson("admin@example.com", "hospital_staff")))
				.andExpect(status().isCreated());

		mvc.perform(post("/api/v1/requests/{id}/cancel", requestId).with(hospitalAdmin("admin")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.detail").value("Only a hospital administrator can do this."));
	}

	@Test
	void anotherHospitalCannotTouchTheRequest() throws Exception {
		String matchId = answer("nimal", "accept");

		donated(hospitalAdmin("other"), matchId).andExpect(status().isNotFound());
		for (String action : new String[] { "fulfil", "cancel" }) {
			mvc.perform(post("/api/v1/requests/{id}/" + action, requestId).with(hospitalAdmin("other")))
					.andExpect(status().isNotFound());
		}
		mvc.perform(get("/api/v1/requests/{id}", requestId).with(hospitalStaff("staff")))
				.andExpect(jsonPath("$.status").value("OPEN"));
	}

	@Test
	void aMatchFromAnotherRequestIsNotFound() throws Exception {
		String matchId = answer("nimal", "accept");
		String other = newRequest();

		mvc.perform(post("/api/v1/requests/{id}/matches/{matchId}/donated", other, matchId)
				.with(hospitalStaff("staff")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Match not found."));
	}

	private String newRequest() throws Exception {
		return JsonPath.read(mvc.perform(create(hospitalStaff("staff"), "O_NEG", 2, "URGENT", TODAY, null))
				.andReturn().getResponse().getContentAsString(), "$.id");
	}

	private ResultActions donated(RequestPostProcessor user, String matchId) throws Exception {
		return mvc.perform(post("/api/v1/requests/{id}/matches/{matchId}/donated", requestId, matchId).with(user));
	}

	// Called before any second request exists, so the donor has just the one match.
	private String matchIdOf(String donorName) throws Exception {
		return JsonPath.read(mvc.perform(get("/api/v1/donors/me/matches").with(donor(donorName)))
				.andReturn().getResponse().getContentAsString(), "$[0].id");
	}

	private String answer(String donorName, String action) throws Exception {
		String matchId = matchIdOf(donorName);
		mvc.perform(post("/api/v1/donors/me/matches/{id}/" + action, matchId).with(donor(donorName)))
				.andExpect(status().isOk());
		return matchId;
	}

}
