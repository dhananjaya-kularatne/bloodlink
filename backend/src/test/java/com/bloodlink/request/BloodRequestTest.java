package com.bloodlink.request;

import static com.bloodlink.TestApi.createHospital;
import static com.bloodlink.TestApi.link;
import static com.bloodlink.TestTokens.donor;
import static com.bloodlink.TestTokens.hospitalAdmin;
import static com.bloodlink.TestTokens.hospitalStaff;
import static com.bloodlink.TestTokens.platformAdmin;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
public class BloodRequestTest {

	private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Colombo"));

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	private String colombo;

	@BeforeEach
	void setUp() throws Exception {
		jdbc.execute("TRUNCATE hospital, app_user CASCADE");
		colombo = createHospital(mvc, "Colombo General", "COLOMBO");
		String kandy = createHospital(mvc, "Kandy Teaching", "KANDY");
		link(mvc, hospitalAdmin("colombo-admin"), colombo);
		link(mvc, hospitalStaff("colombo-staff"), colombo);
		link(mvc, hospitalStaff("kandy-staff"), kandy);
	}

	@Test
	void staffPostARequestForTheirHospital() throws Exception {
		mvc.perform(create(hospitalStaff("colombo-staff"), "A_POS", 2, "URGENT", TODAY.plusDays(2), "  Surgery at 9am "))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").exists())
				.andExpect(jsonPath("$.bloodGroup").value("A_POS"))
				.andExpect(jsonPath("$.unitsNeeded").value(2))
				.andExpect(jsonPath("$.urgency").value("URGENT"))
				.andExpect(jsonPath("$.neededBy").value(TODAY.plusDays(2).toString()))
				.andExpect(jsonPath("$.notes").value("Surgery at 9am"))
				.andExpect(jsonPath("$.status").value("OPEN"))
				.andExpect(jsonPath("$.hospitalId").doesNotExist());
	}

	@Test
	void adminsCanPostRequestsToo() throws Exception {
		mvc.perform(create(hospitalAdmin("colombo-admin"), "O_NEG", 1, "NORMAL", TODAY, null))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.notes").doesNotExist());
	}

	@Test
	void aHospitalSeesOnlyItsOwnRequests() throws Exception {
		String colomboRequest = idOf(create(hospitalStaff("colombo-staff"), "B_POS", 1, "NORMAL", TODAY, null));
		String kandyRequest = idOf(create(hospitalStaff("kandy-staff"), "O_POS", 3, "URGENT", TODAY, null));

		mvc.perform(get("/api/v1/requests").with(hospitalAdmin("colombo-admin")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id").value(colomboRequest));

		mvc.perform(get("/api/v1/requests/{id}", kandyRequest).with(hospitalStaff("colombo-staff")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Blood request not found."));
		mvc.perform(get("/api/v1/requests/{id}", kandyRequest).with(hospitalStaff("kandy-staff")))
				.andExpect(status().isOk());
	}

	@Test
	void openUrgentAndEarliestNeededComeFirst() throws Exception {
		String closed = idOf(create(hospitalStaff("colombo-staff"), "O_NEG", 1, "URGENT", TODAY, null));
		mvc.perform(post("/api/v1/requests/{id}/fulfil", closed).with(hospitalStaff("colombo-staff")))
				.andExpect(status().isOk());
		String normalLater = idOf(create(hospitalStaff("colombo-staff"), "A_NEG", 1, "NORMAL", TODAY.plusDays(5), null));
		String normalSoon = idOf(create(hospitalStaff("colombo-staff"), "A_POS", 1, "NORMAL", TODAY.plusDays(1), null));
		String urgent = idOf(create(hospitalStaff("colombo-staff"), "AB_POS", 1, "URGENT", TODAY.plusDays(7), null));

		mvc.perform(get("/api/v1/requests").with(hospitalStaff("colombo-staff")))
				.andExpect(jsonPath("$[*].id").value(contains(urgent, normalSoon, normalLater, closed)));
	}

	@Test
	void closedRequestsAreNewestFirst() throws Exception {
		String older = idOf(create(hospitalStaff("colombo-staff"), "A_NEG", 1, "NORMAL", TODAY, null));
		String newer = idOf(create(hospitalStaff("colombo-staff"), "AB_POS", 1, "URGENT", TODAY.plusDays(3), null));
		for (String id : new String[] { older, newer }) {
			mvc.perform(post("/api/v1/requests/{id}/fulfil", id).with(hospitalStaff("colombo-staff")))
					.andExpect(status().isOk());
		}

		mvc.perform(get("/api/v1/requests").with(hospitalStaff("colombo-staff")))
				.andExpect(jsonPath("$[*].id").value(contains(newer, older)));
	}

	@Test
	void donorsAndPlatformAdminsCannotUseRequests() throws Exception {
		for (RequestPostProcessor user : new RequestPostProcessor[] { donor("d"), platformAdmin("pa") }) {
			mvc.perform(create(user, "A_POS", 1, "NORMAL", TODAY, null)).andExpect(status().isForbidden());
			mvc.perform(get("/api/v1/requests").with(user)).andExpect(status().isForbidden());
		}
	}

	@Test
	void unlinkedStaffAreToldWhy() throws Exception {
		mvc.perform(create(hospitalStaff("new-staff"), "A_POS", 1, "NORMAL", TODAY, null))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.detail")
						.value("Your account isn't assigned to a hospital yet. Ask your hospital administrator to add you."));
	}

	@Test
	void deactivatedHospitalCannotPostRequests() throws Exception {
		mvc.perform(post("/api/v1/hospitals/{id}/deactivate", colombo).with(platformAdmin("pa")));

		mvc.perform(create(hospitalStaff("colombo-staff"), "A_POS", 1, "NORMAL", TODAY, null))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.detail").value("Your hospital is deactivated. Please contact the platform administrator."));
	}

	@Test
	void neededByDateCannotBeInThePast() throws Exception {
		mvc.perform(create(hospitalStaff("colombo-staff"), "A_POS", 1, "NORMAL", TODAY.minusDays(1), null))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Needed-by date can't be in the past."));
	}

	@Test
	void invalidFieldsAreRejected() throws Exception {
		mvc.perform(create(hospitalStaff("colombo-staff"), "A_POS", 0, "NORMAL", TODAY, null))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.unitsNeeded").value("Ask for at least 1 unit"));
		mvc.perform(create(hospitalStaff("colombo-staff"), "A_POS", 21, "NORMAL", TODAY, null))
				.andExpect(jsonPath("$.errors.unitsNeeded").value("Ask for at most 20 units"));
		mvc.perform(post("/api/v1/requests").with(hospitalStaff("colombo-staff"))
				.contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.bloodGroup").exists())
				.andExpect(jsonPath("$.errors.urgency").exists())
				.andExpect(jsonPath("$.errors.neededBy").exists());
	}

	private String idOf(RequestBuilder request) throws Exception {
		return JsonPath.read(mvc.perform(request).andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString(), "$.id");
	}

	public static RequestBuilder create(RequestPostProcessor user, String bloodGroup, int units, String urgency,
			LocalDate neededBy, String notes) {
		String notesJson = notes == null ? "null" : "\"" + notes + "\"";
		return post("/api/v1/requests").with(user)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"bloodGroup": "%s", "unitsNeeded": %d, "urgency": "%s", "neededBy": "%s", "notes": %s}
						""".formatted(bloodGroup, units, urgency, neededBy, notesJson));
	}

}
