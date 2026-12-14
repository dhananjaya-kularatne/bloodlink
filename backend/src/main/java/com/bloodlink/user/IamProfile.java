package com.bloodlink.user;

import org.springframework.security.oauth2.jwt.Jwt;

/** The profile details Choreo IAM puts in the access token, cleaned up for storage. */
record IamProfile(String email, String givenName, String familyName) {

	static IamProfile from(Jwt jwt) {
		return new IamProfile(
				clean(jwt.getClaimAsString("email"), 320),
				clean(jwt.getClaimAsString("given_name"), 255),
				clean(jwt.getClaimAsString("family_name"), 255));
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
