package com.bloodlink.user;

import java.util.Set;
import java.util.stream.Collectors;

import com.bloodlink.auth.Role;
import com.bloodlink.auth.RolesClaimConverter;
import org.springframework.security.oauth2.jwt.Jwt;

/** The profile details Choreo IAM puts in the access token, cleaned up for storage. */
record IamProfile(String email, String givenName, String familyName, Role hospitalRole) {

	static IamProfile from(Jwt jwt) {
		return new IamProfile(
				clean(jwt.getClaimAsString("email"), 320),
				clean(jwt.getClaimAsString("given_name"), 255),
				clean(jwt.getClaimAsString("family_name"), 255),
				hospitalRole(jwt));
	}

	// Read the same way as for access checks; admin wins if a token has both hospital roles.
	private static Role hospitalRole(Jwt jwt) {
		Set<Role> roles = new RolesClaimConverter().convert(jwt).stream()
				.flatMap(authority -> Role.fromAuthority(authority.getAuthority()).stream())
				.collect(Collectors.toSet());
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
