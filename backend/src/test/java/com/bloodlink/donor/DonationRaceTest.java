package com.bloodlink.donor;

import static com.bloodlink.TestApi.createHospital;
import static com.bloodlink.TestApi.link;
import static com.bloodlink.TestApi.saveDonorProfile;
import static com.bloodlink.TestTokens.donor;
import static com.bloodlink.TestTokens.hospitalStaff;
import static com.bloodlink.request.BloodRequestTest.create;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import com.bloodlink.TestcontainersConfiguration;
import com.bloodlink.common.BloodGroup;
import com.bloodlink.common.District;
import com.bloodlink.user.AppUser;
import com.bloodlink.user.UserService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

/** A donor editing their profile at the moment a hospital records their donation. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class DonationRaceTest {

	private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Colombo"));

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private TransactionTemplate transaction;

	@Autowired
	private DonorService donors;

	@Autowired
	private UserService users;

	@BeforeEach
	void setUp() throws Exception {
		jdbc.execute("TRUNCATE hospital, app_user CASCADE");
		link(mvc, hospitalStaff("staff"), createHospital(mvc, "Colombo General", "COLOMBO"));
		saveDonorProfile(mvc, donor("nimal"), "O_NEG", "COLOMBO", TODAY.minusYears(30), null, true);
	}

	@Test
	void aDonationRecordedDuringAProfileSaveIsKept() throws Exception {
		String requestId = JsonPath.read(mvc.perform(create(hospitalStaff("staff"), "O_NEG", 1, "URGENT", TODAY, null))
				.andReturn().getResponse().getContentAsString(), "$.id");
		String matchId = JsonPath.read(mvc.perform(get("/api/v1/donors/me/matches").with(donor("nimal")))
				.andReturn().getResponse().getContentAsString(), "$[0].id");
		mvc.perform(post("/api/v1/donors/me/matches/{id}/accept", matchId).with(donor("nimal")))
				.andExpect(status().isOk());
		AppUser nimal = users.syncFromToken(token("nimal"));

		CompletableFuture<Integer> donated = transaction.execute(tx -> {
			// The donor's save, with a new phone number and no donation date, is still open.
			donors.save(nimal, new DonorProfileRequest(BloodGroup.O_NEG, District.COLOMBO, "0779999999",
					TODAY.minusYears(30), null, true, null));
			CompletableFuture<Integer> marking = CompletableFuture.supplyAsync(() -> markDonated(requestId, matchId));
			assertThat(waitBriefly(marking)).as("the hospital waits for the donor's save").isFalse();
			return marking;
		});

		assertThat(donated.get(10, TimeUnit.SECONDS)).isEqualTo(200);
		mvc.perform(get("/api/v1/donors/me").with(donor("nimal")))
				.andExpect(jsonPath("$.phone").value("+94779999999"))
				.andExpect(jsonPath("$.lastDonationDate").value(TODAY.toString()));
	}

	private int markDonated(String requestId, String matchId) {
		try {
			return mvc.perform(post("/api/v1/requests/{id}/matches/{matchId}/donated", requestId, matchId)
					.with(hospitalStaff("staff"))).andReturn().getResponse().getStatus();
		}
		catch (Exception ex) {
			throw new IllegalStateException(ex);
		}
	}

	private static boolean waitBriefly(CompletableFuture<?> future) {
		try {
			future.get(1, TimeUnit.SECONDS);
			return true;
		}
		catch (TimeoutException ex) {
			return false;
		}
		catch (Exception ex) {
			throw new IllegalStateException(ex);
		}
	}

	private static Jwt token(String subject) {
		return Jwt.withTokenValue("token").header("alg", "RS256").subject(subject)
				.claim("email", subject + "@example.com")
				.claim("email_verified", true)
				.claim("given_name", subject)
				.build();
	}

}
