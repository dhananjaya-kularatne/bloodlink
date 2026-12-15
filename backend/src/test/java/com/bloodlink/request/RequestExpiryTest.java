package com.bloodlink.request;

import static com.bloodlink.TestApi.createHospital;
import static com.bloodlink.TestApi.link;
import static com.bloodlink.TestApi.saveDonorProfile;
import static com.bloodlink.TestTokens.donor;
import static com.bloodlink.TestTokens.hospitalStaff;
import static com.bloodlink.request.BloodRequestTest.create;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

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

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class RequestExpiryTest {

	private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Colombo"));

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	private String dueToday;

	private String overdue;

	@BeforeEach
	void setUp() throws Exception {
		jdbc.execute("TRUNCATE hospital, app_user CASCADE");
		link(mvc, hospitalStaff("staff"), createHospital(mvc, "Colombo General", "COLOMBO"));
		saveDonorProfile(mvc, donor("nimal"), "O_NEG", "COLOMBO", TODAY.minusYears(30), null, true);
		dueToday = post();
		overdue = post();
		// The API refuses past dates, so move one request's date back as if days had passed.
		jdbc.update("UPDATE blood_request SET needed_by = ? WHERE id = ?::uuid", TODAY.minusDays(1), overdue);
	}

	@Test
	void requestPastItsDateIsExpiredWhenRead() throws Exception {
		mvc.perform(get("/api/v1/requests/{id}", overdue).with(hospitalStaff("staff")))
				.andExpect(jsonPath("$.status").value("EXPIRED"));
		mvc.perform(get("/api/v1/requests/{id}", dueToday).with(hospitalStaff("staff")))
				.andExpect(jsonPath("$.status").value("OPEN"));

		assertThat(jdbc.queryForObject("SELECT status FROM blood_request WHERE id = ?::uuid", String.class, overdue))
				.isEqualTo("EXPIRED");
	}

	@Test
	void hospitalListShowsExpiredRequests() throws Exception {
		mvc.perform(get("/api/v1/requests").with(hospitalStaff("staff")))
				.andExpect(jsonPath("$[?(@.id == '%s')].status".formatted(overdue)).value("EXPIRED"))
				.andExpect(jsonPath("$[?(@.id == '%s')].status".formatted(dueToday)).value("OPEN"));
	}

	@Test
	void readingDonorMatchesAlsoExpiresOverdueRequests() throws Exception {
		mvc.perform(get("/api/v1/donors/me/matches").with(donor("nimal")));

		assertThat(jdbc.queryForObject("SELECT status FROM blood_request WHERE id = ?::uuid", String.class, overdue))
				.isEqualTo("EXPIRED");
	}

	@Test
	void closedRequestsAreNotExpired() throws Exception {
		jdbc.update("UPDATE blood_request SET status = 'FULFILLED' WHERE id = ?::uuid", overdue);

		mvc.perform(get("/api/v1/requests/{id}", overdue).with(hospitalStaff("staff")))
				.andExpect(jsonPath("$.status").value("FULFILLED"));
	}

	private String post() throws Exception {
		return JsonPath.read(mvc.perform(create(hospitalStaff("staff"), "O_NEG", 1, "NORMAL", TODAY, null))
				.andReturn().getResponse().getContentAsString(), "$.id");
	}

}
