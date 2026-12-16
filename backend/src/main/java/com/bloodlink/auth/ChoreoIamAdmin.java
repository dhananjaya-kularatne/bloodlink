package com.bloodlink.auth;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

/** Calls Choreo IAM's management API with the backend's own machine token (client credentials). */
@Component
class ChoreoIamAdmin implements IamRoles, IamUsers {

	private static final Logger log = LoggerFactory.getLogger(ChoreoIamAdmin.class);

	private static final int PAGE_SIZE = 100;

	private final IamAdminProperties admin;

	private final String issuer;

	private final RestClient rest;

	private final Map<Role, String> roleIds = new ConcurrentHashMap<>();

	private String token;

	private Instant tokenExpiresAt = Instant.MIN;

	@Autowired
	ChoreoIamAdmin(IamProperties iam, IamAdminProperties admin) {
		this(iam, admin, RestClient.builder());
	}

	ChoreoIamAdmin(IamProperties iam, IamAdminProperties admin, RestClient.Builder builder) {
		this.admin = admin;
		this.issuer = iam.issuer();
		this.rest = builder.baseUrl(iam.issuer()).build();
	}

	@Override
	public void assign(String iamUserId, Role role) {
		// 409 means the user already has the role, which is what we wanted.
		change(iamUserId, role, "add", HttpStatus.CONFLICT);
	}

	@Override
	public void remove(String iamUserId, Role role) {
		// 404 means the user no longer has the role, which is what we wanted.
		change(iamUserId, role, "remove", HttpStatus.NOT_FOUND);
	}

	private void change(String iamUserId, Role role, String action, HttpStatus alreadyDone) {
		// The machine app could change any role, so the backend limits itself to the two hospital roles.
		if (role != Role.HOSPITAL_ADMIN && role != Role.HOSPITAL_STAFF) {
			throw new IllegalArgumentException("BloodLink only changes hospital roles, not " + role.claimValue());
		}
		if (!admin.configured()) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"Adding staff isn't available right now. Please contact the platform administrator.");
		}
		try {
			String roleId = roleId(role);
			String bearer = token();
			try {
				rest.post()
						.uri("/roles/{id}/assignments/{action}", roleId, action)
						.headers(headers -> headers.setBearerAuth(bearer))
						.contentType(MediaType.APPLICATION_JSON)
						.body(Map.of("assignments", List.of(Map.of("type", "user", "id", iamUserId))))
						.retrieve()
						.toBodilessEntity();
			}
			catch (HttpClientErrorException error) {
				if (!error.getStatusCode().isSameCodeAs(alreadyDone)) {
					throw error;
				}
			}
		}
		catch (RestClientException | IllegalStateException failure) {
			log.warn("Choreo IAM refused to {} role {} for user {}", action, role.claimValue(), iamUserId, failure);
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
					"The role couldn't be updated. Please try again in a moment.");
		}
	}

	// Best effort: a missing username must never block someone from using BloodLink.
	@Override
	public Optional<String> username(String iamUserId) {
		if (!admin.configured()) {
			return Optional.empty();
		}
		try {
			UserEntry user = rest.get()
					.uri("/users/{id}", iamUserId)
					.headers(headers -> headers.setBearerAuth(token()))
					.retrieve()
					.body(UserEntry.class);
			return Optional.ofNullable(user)
					.map(UserEntry::attributes)
					.map(attributes -> attributes.get("username"))
					.filter(String.class::isInstance)
					.map(String.class::cast);
		}
		catch (RestClientException | IllegalStateException failure) {
			log.warn("Couldn't read the username of user {} from Choreo IAM", iamUserId, failure);
			return Optional.empty();
		}
	}

	// Role IDs never change, so each is looked up once by its name.
	private String roleId(Role role) {
		return roleIds.computeIfAbsent(role, this::findRoleId);
	}

	private String findRoleId(Role role) {
		for (int offset = 0;; offset += PAGE_SIZE) {
			RolePage page = rest.get()
					.uri("/roles?limit={limit}&offset={offset}", PAGE_SIZE, offset)
					.headers(headers -> headers.setBearerAuth(token()))
					.retrieve()
					.body(RolePage.class);
			List<RoleEntry> roles = page == null || page.roles() == null ? List.of() : page.roles();
			for (RoleEntry entry : roles) {
				if (role.claimValue().equals(entry.name())) {
					return entry.id();
				}
			}
			if (roles.size() < PAGE_SIZE) {
				throw new IllegalStateException("Choreo IAM has no role named " + role.claimValue());
			}
		}
	}

	// Reuses the machine token until a minute before it expires.
	private synchronized String token() {
		if (token == null || Instant.now().isAfter(tokenExpiresAt)) {
			MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
			form.add("grant_type", "client_credentials");
			if (admin.scope() != null && !admin.scope().isBlank()) {
				form.add("scope", admin.scope());
			}
			// Choreo IAM needs to know the token is for its own management API.
			form.add("resource", issuer);
			Map<?, ?> response = rest.post()
					.uri("/oauth2/token")
					.headers(headers -> headers.setBasicAuth(admin.clientId(), admin.clientSecret()))
					.contentType(MediaType.APPLICATION_FORM_URLENCODED)
					.body(form)
					.retrieve()
					.body(Map.class);
			if (response == null || !(response.get("access_token") instanceof String accessToken)) {
				throw new IllegalStateException("Choreo IAM returned no access token");
			}
			long lifetime = response.get("expires_in") instanceof Number seconds ? seconds.longValue() : 300;
			token = accessToken;
			tokenExpiresAt = Instant.now().plusSeconds(Math.max(lifetime - 60, 0));
		}
		return token;
	}

	record RolePage(List<RoleEntry> roles) {
	}

	record RoleEntry(String id, String name) {
	}

	record UserEntry(Map<String, Object> attributes) {
	}

}
