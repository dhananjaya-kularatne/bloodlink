package com.bloodlink.auth;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

/** The calls BloodLink makes to Choreo IAM's role API, checked against a fake server. */
class ChoreoIamAdminTest {

	private static final String IAM = "https://iam.test.example";

	private static final IamProperties PROPERTIES =
			new IamProperties(IAM, IAM + "/oauth2/jwks", "spa-client");

	private static final IamAdminProperties ADMIN = new IamAdminProperties("machine", "secret", "system");

	private MockRestServiceServer server;

	private ChoreoIamAdmin roles;

	@BeforeEach
	void setUp() {
		RestClient.Builder builder = RestClient.builder();
		server = MockRestServiceServer.bindTo(builder).build();
		roles = new ChoreoIamAdmin(PROPERTIES, ADMIN, builder);
	}

	@Test
	void assignsAndRemovesWithOneTokenAndOneRoleLookup() {
		server.expect(once(), requestTo(IAM + "/oauth2/token"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header("Authorization", "Basic bWFjaGluZTpzZWNyZXQ="))
				.andExpect(content().string("grant_type=client_credentials&scope=system&resource=https%3A%2F%2Fiam.test.example"))
				.andRespond(withSuccess("{\"access_token\": \"t1\", \"expires_in\": 3600}", MediaType.APPLICATION_JSON));
		server.expect(once(), requestTo(IAM + "/roles?limit=100&offset=0"))
				.andExpect(header("Authorization", "Bearer t1"))
				.andRespond(withSuccess("""
						{"roles": [{"id": "r-admin", "name": "hospital_admin"},
						           {"id": "r-staff", "name": "hospital_staff"}]}
						""", MediaType.APPLICATION_JSON));
		server.expect(once(), requestTo(IAM + "/roles/r-staff/assignments/add"))
				.andExpect(header("Authorization", "Bearer t1"))
				.andExpect(content().json("{\"assignments\": [{\"type\": \"user\", \"id\": \"user-1\"}]}"))
				.andRespond(withStatus(HttpStatus.NO_CONTENT));
		server.expect(once(), requestTo(IAM + "/roles/r-staff/assignments/remove"))
				.andRespond(withStatus(HttpStatus.NO_CONTENT));

		roles.assign("user-1", Role.HOSPITAL_STAFF);
		roles.remove("user-1", Role.HOSPITAL_STAFF);

		server.verify();
	}

	@Test
	void alreadyDoneCountsAsDone() {
		expectTokenAndRoles();
		server.expect(requestTo(IAM + "/roles/r-admin/assignments/add")).andRespond(withStatus(HttpStatus.CONFLICT));
		server.expect(requestTo(IAM + "/roles/r-admin/assignments/remove")).andRespond(withStatus(HttpStatus.NOT_FOUND));

		roles.assign("user-1", Role.HOSPITAL_ADMIN);
		roles.remove("user-1", Role.HOSPITAL_ADMIN);

		server.verify();
	}

	@Test
	void refusalIsA502() {
		expectTokenAndRoles();
		server.expect(requestTo(IAM + "/roles/r-admin/assignments/add")).andRespond(withStatus(HttpStatus.FORBIDDEN));

		assertThatThrownBy(() -> roles.assign("user-1", Role.HOSPITAL_ADMIN))
				.isInstanceOfSatisfying(ResponseStatusException.class,
						error -> org.assertj.core.api.Assertions.assertThat(error.getStatusCode())
								.isEqualTo(HttpStatus.BAD_GATEWAY));
	}

	@Test
	void neverTouchesRolesOtherThanHospitalOnes() {
		assertThatThrownBy(() -> roles.assign("user-1", Role.PLATFORM_ADMIN))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> roles.remove("user-1", Role.PLATFORM_ADMIN))
				.isInstanceOf(IllegalArgumentException.class);
		server.verify();
	}

	@Test
	void missingSetupIsA503WithoutCallingChoreo() {
		ChoreoIamAdmin unconfigured = new ChoreoIamAdmin(PROPERTIES, new IamAdminProperties("", "", "system"),
				RestClient.builder());

		assertThatThrownBy(() -> unconfigured.assign("user-1", Role.HOSPITAL_ADMIN))
				.isInstanceOfSatisfying(ResponseStatusException.class,
						error -> org.assertj.core.api.Assertions.assertThat(error.getStatusCode())
								.isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
	}

	@Test
	void readsTheUsernameAndGivesUpQuietly() {
		server.expect(requestTo(IAM + "/oauth2/token"))
				.andRespond(withSuccess("{\"access_token\": \"t1\", \"expires_in\": 3600}", MediaType.APPLICATION_JSON));
		server.expect(requestTo(IAM + "/users/user-1"))
				.andExpect(header("Authorization", "Bearer t1"))
				.andRespond(withSuccess("{\"id\": \"user-1\", \"attributes\": {\"username\": \"kula123\"}}",
						MediaType.APPLICATION_JSON));
		server.expect(requestTo(IAM + "/users/user-2")).andRespond(withStatus(HttpStatus.FORBIDDEN));

		org.assertj.core.api.Assertions.assertThat(roles.username("user-1")).contains("kula123");
		org.assertj.core.api.Assertions.assertThat(roles.username("user-2")).isEmpty();
		server.verify();
	}

	private void expectTokenAndRoles() {
		server.expect(requestTo(IAM + "/oauth2/token"))
				.andRespond(withSuccess("{\"access_token\": \"t1\", \"expires_in\": 3600}", MediaType.APPLICATION_JSON));
		server.expect(requestTo(IAM + "/roles?limit=100&offset=0"))
				.andRespond(withSuccess("{\"roles\": [{\"id\": \"r-admin\", \"name\": \"hospital_admin\"}]}",
						MediaType.APPLICATION_JSON));
	}

}
