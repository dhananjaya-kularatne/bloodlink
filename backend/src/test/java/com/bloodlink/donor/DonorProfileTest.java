package com.bloodlink.donor;

import static com.bloodlink.TestTokens.donor;
import static com.bloodlink.TestTokens.hospitalAdmin;
import static com.bloodlink.TestTokens.hospitalStaff;
import static com.bloodlink.TestTokens.platformAdmin;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.ZoneId;

import com.bloodlink.TestcontainersConfiguration;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class DonorProfileTest {

	private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Colombo"));

	private static final String BORN_1995 = "1995-04-12";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@BeforeEach
	void emptyTables() {
		jdbc.execute("TRUNCATE donor_profile, hospital, app_user CASCADE");
	}

	@Test
	void newDonorHasNoProfileYet() throws Exception {
		mvc.perform(get("/api/v1/donors/me").with(donor("nimal")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("You have not created a donor profile yet."));
	}

	@Test
	void donorCreatesAndReadsTheirProfile() throws Exception {
		mvc.perform(save(donor("nimal"), profile("O_POS", "COLOMBO", "0771234567", BORN_1995, null, true)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.bloodGroup").value("O_POS"))
				.andExpect(jsonPath("$.phone").value("+94771234567"));

		mvc.perform(get("/api/v1/donors/me").with(donor("nimal")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.district").value("COLOMBO"))
				.andExpect(jsonPath("$.dateOfBirth").value(BORN_1995))
				.andExpect(jsonPath("$.lastDonationDate").doesNotExist())
				.andExpect(jsonPath("$.available").value(true))
				.andExpect(jsonPath("$.userId").doesNotExist())
				.andExpect(jsonPath("$.id").doesNotExist());
	}

	@Test
	void donorUpdatesTheirProfile() throws Exception {
		mvc.perform(save(donor("nimal"), profile("O_POS", "COLOMBO", "0771234567", BORN_1995, null, true)));

		mvc.perform(save(donor("nimal"), profile("O_POS", "KANDY", "+94719876543", BORN_1995, "2026-06-01", false)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.district").value("KANDY"))
				.andExpect(jsonPath("$.phone").value("+94719876543"))
				.andExpect(jsonPath("$.lastDonationDate").value("2026-06-01"))
				.andExpect(jsonPath("$.available").value(false));
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM donor_profile", Long.class))
				.isEqualTo(1);
	}

	@Test
	void donorCannotReadOrEditAnotherDonorsProfile() throws Exception {
		mvc.perform(save(donor("nimal"), profile("O_NEG", "COLOMBO", "0771234567", BORN_1995, null, true)));

		// Ayesha has no profile, so she gets 404 rather than Nimal's.
		mvc.perform(get("/api/v1/donors/me").with(donor("ayesha")))
				.andExpect(status().isNotFound());
		mvc.perform(save(donor("ayesha"), profile("AB_POS", "GALLE", "0712222222", "1990-01-01", null, false)))
				.andExpect(status().isOk());

		mvc.perform(get("/api/v1/donors/me").with(donor("nimal")))
				.andExpect(jsonPath("$.bloodGroup").value("O_NEG"))
				.andExpect(jsonPath("$.phone").value("+94771234567"));
		// No endpoint takes a donor or profile ID.
		String nimalsUserId = jdbc.queryForObject("SELECT id FROM app_user WHERE iam_subject = 'nimal'", String.class);
		mvc.perform(get("/api/v1/donors/{id}", nimalsUserId).with(donor("ayesha")))
				.andExpect(status().isNotFound());
	}

	@Test
	void hospitalsAndPlatformAdminsCannotUseDonorProfiles() throws Exception {
		for (RequestPostProcessor user : new RequestPostProcessor[] { hospitalAdmin("ha"), hospitalStaff("hs"),
				platformAdmin("pa") }) {
			mvc.perform(get("/api/v1/donors/me").with(user)).andExpect(status().isForbidden());
			mvc.perform(save(user, profile("O_POS", "COLOMBO", "0771234567", BORN_1995, null, true)))
					.andExpect(status().isForbidden());
		}
	}

	@Test
	void donorTogglesAvailability() throws Exception {
		mvc.perform(save(donor("nimal"), profile("B_POS", "MATARA", "0771234567", BORN_1995, null, true)));

		mvc.perform(put("/api/v1/donors/me/availability").with(donor("nimal"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"available\": false}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.available").value(false))
				.andExpect(jsonPath("$.bloodGroup").value("B_POS"));
	}

	@Test
	void availabilityNeedsAProfile() throws Exception {
		mvc.perform(put("/api/v1/donors/me/availability").with(donor("nimal"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"available\": true}"))
				.andExpect(status().isNotFound());
	}

	@Test
	void invalidFieldsAreListed() throws Exception {
		mvc.perform(save(donor("nimal"), "{\"phone\": \"12345\", \"dateOfBirth\": \"" + TODAY.plusDays(1) + "\","
				+ " \"lastDonationDate\": \"" + TODAY.plusDays(1) + "\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.bloodGroup").exists())
				.andExpect(jsonPath("$.errors.district").exists())
				.andExpect(jsonPath("$.errors.phone").value("Enter a Sri Lankan mobile number, such as 0771234567"))
				.andExpect(jsonPath("$.errors.dateOfBirth").exists())
				.andExpect(jsonPath("$.errors.lastDonationDate").exists())
				.andExpect(jsonPath("$.errors.available").exists());
	}

	@Test
	void unknownBloodGroupIsRejected() throws Exception {
		mvc.perform(save(donor("nimal"), profile("C_POS", "COLOMBO", "0771234567", BORN_1995, null, true)))
				.andExpect(status().isBadRequest());
	}

	@Test
	void impossibleDatesAreRejected() throws Exception {
		mvc.perform(save(donor("nimal"),
				profile("O_POS", "COLOMBO", "0771234567", TODAY.minusYears(10).toString(), null, true)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Date of birth must make you between 16 and 100 years old."));
		mvc.perform(save(donor("nimal"), profile("O_POS", "COLOMBO", "0771234567", BORN_1995, "1990-01-01", true)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Last donation date can't be before your date of birth."));
	}

	private static RequestBuilder save(RequestPostProcessor user, String json) {
		return put("/api/v1/donors/me").with(user).contentType(MediaType.APPLICATION_JSON).content(json);
	}

	private static String profile(String bloodGroup, String district, String phone, String dateOfBirth,
			String lastDonationDate, boolean available) {
		return """
				{"bloodGroup": "%s", "district": "%s", "phone": "%s", "dateOfBirth": "%s",
				 "lastDonationDate": %s, "available": %s}"""
				.formatted(bloodGroup, district, phone, dateOfBirth,
						lastDonationDate == null ? "null" : "\"" + lastDonationDate + "\"", available);
	}

}
