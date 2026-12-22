package com.bloodlink.hospital;

import static com.bloodlink.TestTokens.donor;
import static com.bloodlink.TestTokens.hospitalAdmin;
import static com.bloodlink.TestTokens.hospitalStaff;
import static com.bloodlink.TestTokens.platformAdmin;
import static com.bloodlink.TestTokens.unverifiedDonor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.bloodlink.FakeIamRoles;
import com.bloodlink.TestApi;
import com.bloodlink.TestcontainersConfiguration;
import com.bloodlink.auth.Role;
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

/** A hospital admin managing their own hospital's staff and fellow admins. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class OwnMembersTest {

	private static final String NO_ACCOUNT =
			"No BloodLink account uses this email. Ask them to sign up and sign in to BloodLink first.";

	private static final RequestPostProcessor ADMIN = hospitalAdmin("colombo-admin");

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private FakeIamRoles iamRoles;

	private String colombo;

	private String kandy;

	@BeforeEach
	void setUp() throws Exception {
		jdbc.execute("TRUNCATE hospital, app_user CASCADE");
		iamRoles.reset();
		colombo = TestApi.createHospital(mvc, "Colombo General", "COLOMBO");
		kandy = TestApi.createHospital(mvc, "Kandy Teaching", "KANDY");
		TestApi.link(mvc, ADMIN, colombo);
	}

	@Test
	void adminLinksAStaffAccountToTheirHospital() throws Exception {
		signIn(hospitalStaff("new-staff"));

		mvc.perform(addMember(ADMIN, "New-Staff@example.com", "hospital_staff"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.email").value("new-staff@example.com"))
				.andExpect(jsonPath("$.role").value("hospital_staff"));

		mvc.perform(get("/api/v1/hospitals/mine").with(hospitalStaff("new-staff")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(colombo));
	}

	@Test
	void anAccountWithAnUnverifiedEmailCantBeGivenAHospitalRole() throws Exception {
		signIn(unverifiedDonor("claims-staff"));

		mvc.perform(addMember(ADMIN, "claims-staff@example.com", "hospital_staff"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value(
						"This account's email isn't verified yet. Ask them to verify it, then sign in to BloodLink again."));
		assertThat(iamRoles.rolesOf("claims-staff")).isEmpty();

		// Once they verify and sign in again, the same request works.
		signIn(donor("claims-staff"));
		mvc.perform(addMember(ADMIN, "claims-staff@example.com", "hospital_staff"))
				.andExpect(status().isCreated());
	}

	@Test
	void adminSeesTheirHospitalsMembersWithRoles() throws Exception {
		signIn(hospitalStaff("new-staff"));
		mvc.perform(addMember(ADMIN, "new-staff@example.com", "hospital_staff"));
		TestApi.link(mvc, hospitalAdmin("kandy-admin"), kandy);

		mvc.perform(get("/api/v1/hospitals/mine/members").with(ADMIN))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].email", containsInAnyOrder("colombo-admin@example.com", "new-staff@example.com")))
				.andExpect(jsonPath("$[*].role", containsInAnyOrder("hospital_admin", "hospital_staff")));
	}

	@Test
	void adminAddsAnotherAdmin() throws Exception {
		signIn(hospitalAdmin("second-admin"));

		mvc.perform(addMember(ADMIN, "second-admin@example.com", "hospital_admin"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.role").value("hospital_admin"));

		mvc.perform(get("/api/v1/hospitals/mine/members").with(hospitalAdmin("second-admin")))
				.andExpect(status().isOk());
	}

	@Test
	void anAdminChangedToStaffLosesAdminRightsBeforeTheirTokenExpires() throws Exception {
		RequestPostProcessor second = hospitalAdmin("second-admin");
		signIn(second);
		mvc.perform(addMember(ADMIN, "second-admin@example.com", "hospital_admin")).andExpect(status().isCreated());
		mvc.perform(addMember(ADMIN, "second-admin@example.com", "hospital_staff")).andExpect(status().isCreated());

		// Their token still says hospital_admin, but BloodLink's saved role now wins.
		for (RequestBuilder adminOnly : new RequestBuilder[] {
				get("/api/v1/hospitals/mine/members").with(second),
				addMember(second, "colombo-admin@example.com", "hospital_staff"),
				delete("/api/v1/hospitals/mine/members/{id}", UUID.randomUUID()).with(second) }) {
			mvc.perform(adminOnly)
					.andExpect(status().isForbidden())
					.andExpect(jsonPath("$.detail").value("Only a hospital administrator can do this."));
		}
		mvc.perform(get("/api/v1/hospitals/mine").with(second)).andExpect(status().isOk());
	}

	@Test
	void adminGivesASignedUpAccountTheStaffRole() throws Exception {
		signIn(donor("d"));

		mvc.perform(addMember(ADMIN, "d@example.com", "hospital_staff"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.role").value("hospital_staff"));
		assertThat(iamRoles.rolesOf("d")).containsExactly(Role.HOSPITAL_STAFF);
	}

	@Test
	void unknownAndPlatformAdminEmailsGetTheSameAnswer() throws Exception {
		signIn(platformAdmin("pa"));

		for (String email : new String[] { "nobody@example.com", "pa@example.com" }) {
			mvc.perform(addMember(ADMIN, email, "hospital_staff"))
					.andExpect(status().isNotFound())
					.andExpect(jsonPath("$.detail").value(NO_ACCOUNT));
		}
	}

	@Test
	void adminCannotChangeTheirOwnRole() throws Exception {
		mvc.perform(addMember(ADMIN, "colombo-admin@example.com", "hospital_staff"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value(
						"You can't change your own role. Ask another administrator of your hospital or the platform administrator."));
	}

	@Test
	void staffOfAnotherHospitalCannotBeTaken() throws Exception {
		TestApi.link(mvc, hospitalStaff("kandy-staff"), kandy);

		mvc.perform(addMember(ADMIN, "kandy-staff@example.com", "hospital_staff"))
				.andExpect(status().isConflict());
		mvc.perform(get("/api/v1/hospitals/mine").with(hospitalStaff("kandy-staff")))
				.andExpect(jsonPath("$.id").value(kandy));
	}

	@Test
	void adminRemovesTheirStaff() throws Exception {
		signIn(donor("new-staff"));
		String staffId = JsonPath.read(mvc.perform(addMember(ADMIN, "new-staff@example.com", "hospital_staff"))
				.andReturn().getResponse().getContentAsString(), "$.id");

		mvc.perform(delete("/api/v1/hospitals/mine/members/{userId}", staffId).with(ADMIN))
				.andExpect(status().isNoContent());
		assertThat(iamRoles.rolesOf("new-staff")).isEmpty();
		mvc.perform(get("/api/v1/hospitals/mine").with(hospitalStaff("new-staff")))
				.andExpect(status().isForbidden());
	}

	@Test
	void adminRemovesAnotherAdmin() throws Exception {
		TestApi.link(mvc, hospitalAdmin("second-admin"), colombo);

		mvc.perform(delete("/api/v1/hospitals/mine/members/{userId}", idOf(hospitalAdmin("second-admin"))).with(ADMIN))
				.andExpect(status().isNoContent());
		mvc.perform(get("/api/v1/hospitals/mine").with(hospitalAdmin("second-admin")))
				.andExpect(status().isForbidden());
	}

	@Test
	void adminCannotRemoveThemselvesOrAnotherHospitalsStaff() throws Exception {
		String adminId = idOf(ADMIN);
		TestApi.link(mvc, hospitalStaff("kandy-staff"), kandy);

		mvc.perform(delete("/api/v1/hospitals/mine/members/{userId}", adminId).with(ADMIN))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail")
						.value("You can't remove yourself. Ask another administrator of your hospital or the platform administrator."));
		mvc.perform(delete("/api/v1/hospitals/mine/members/{userId}", idOf(hospitalStaff("kandy-staff"))).with(ADMIN))
				.andExpect(status().isNotFound());
	}

	@Test
	void deactivatedHospitalCannotChangeItsStaff() throws Exception {
		signIn(hospitalStaff("new-staff"));
		mvc.perform(post("/api/v1/hospitals/{id}/deactivate", colombo).with(platformAdmin("pa")));

		mvc.perform(addMember(ADMIN, "new-staff@example.com", "hospital_staff"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.detail").value("Your hospital is deactivated. Please contact the platform administrator."));
	}

	@Test
	void onlyHospitalAdminsManageTheirStaff() throws Exception {
		TestApi.link(mvc, hospitalStaff("colombo-staff"), colombo);
		signIn(hospitalStaff("new-staff"));

		for (RequestPostProcessor user : new RequestPostProcessor[] { hospitalStaff("colombo-staff"), donor("d"),
				platformAdmin("pa") }) {
			mvc.perform(get("/api/v1/hospitals/mine/members").with(user))
					.andExpect(status().isForbidden());
			mvc.perform(addMember(user, "new-staff@example.com", "hospital_staff"))
					.andExpect(status().isForbidden());
		}
	}

	@Test
	void unlinkedAdminIsToldWhy() throws Exception {
		mvc.perform(get("/api/v1/hospitals/mine/members").with(hospitalAdmin("new-admin")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.detail").value(
						"Your account isn't assigned to a hospital yet. Ask your hospital administrator to add you."));
	}

	private void signIn(RequestPostProcessor user) throws Exception {
		mvc.perform(get("/api/v1/me").with(user)).andExpect(status().isOk());
	}

	private String idOf(RequestPostProcessor user) throws Exception {
		return JsonPath.read(mvc.perform(get("/api/v1/me").with(user))
				.andReturn().getResponse().getContentAsString(), "$.id");
	}

	private static RequestBuilder addMember(RequestPostProcessor user, String email, String role) {
		return post("/api/v1/hospitals/mine/members").with(user)
				.contentType(MediaType.APPLICATION_JSON)
				.content(TestApi.memberJson(email, role));
	}

}
