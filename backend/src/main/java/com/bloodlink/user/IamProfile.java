package com.bloodlink.user;

import java.time.Instant;
import java.util.Set;
import java.util.stream.Collectors;

import com.bloodlink.auth.Role;
import com.bloodlink.auth.RolesClaimConverter;
import org.springframework.security.oauth2.jwt.Jwt;

/** The profile details Choreo IAM puts in the access token, cleaned up for storage. */
record IamProfile(String username, String email, boolean emailVerified, String givenName, String familyName,
		Role hospitalRole, boolean platformAdmin, Instant issuedAt) {

	static IamProfile from(Jwt jwt) {
		Set<Role> roles = roles(jwt);
		String username = jwt.hasClaim("username") ? jwt.getClaimAsString("username")
				: jwt.getClaimAsString("preferred_username");
		return new IamProfile(
				clean(username, 255),
				clean(jwt.getClaimAsString("email"), 320),
				emailVerified(jwt),
				clean(jwt.getClaimAsString("given_name"), 255),
				clean(jwt.getClaimAsString("family_name"), 255),
				hospitalRole(roles),
				roles.contains(Role.PLATFORM_ADMIN),
				jwt.getIssuedAt());
	}

	// Choreo IAM may send true or "true"; anything else counts as unverified.
	private static boolean emailVerified(Jwt jwt) {
		return "true".equalsIgnoreCase(String.valueOf(jwt.getClaims().get("email_verified")));
	}

	// Read the same way as for access checks.
	private static Set<Role> roles(Jwt jwt) {
		return new RolesClaimConverter().convert(jwt).stream()
				.flatMap(authority -> Role.fromAuthority(authority.getAuthority()).stream())
				.collect(Collectors.toSet());
	}

	// Admin wins if a token has both hospital roles.
	private static Role hospitalRole(Set<Role> roles) {
		if (roles.contains(Role.HOSPITAL_ADMIN)) {
			return Role.HOSPITAL_ADMIN;
		}
		return roles.contains(Role.HOSPITAL_STAFF) ? Role.HOSPITAL_STAFF : null;
	}

	// Trims spaces (IAM sent " Admin"), stores blanks as null and fits the column size.
	private static String clean(String value, int maxLength) {
		if (value == null || value.isBlank()) {
			return null;
		}
		String trimmed = value.strip();
		return trimmed.length() > maxLength ? trimmed.substring(0, maxLength) : trimmed;
	}

}
