package com.bloodlink.auth;

import java.util.Arrays;
import java.util.Optional;

/** What a signed-in user is allowed to do in BloodLink. */
public enum Role {

	PLATFORM_ADMIN("platform_admin"),
	HOSPITAL_ADMIN("hospital_admin"),
	HOSPITAL_STAFF("hospital_staff"),
	// Donors sign themselves up and have no IAM role.
	DONOR("donor");

	private final String claimValue;

	Role(String claimValue) {
		this.claimValue = claimValue;
	}

	public String claimValue() {
		return claimValue;
	}

	public String authority() {
		return "ROLE_" + name();
	}

	static Optional<Role> fromClaim(String value) {
		return Arrays.stream(values())
				.filter(role -> role != DONOR && role.claimValue.equals(value))
				.findFirst();
	}

	public static Optional<Role> fromAuthority(String authority) {
		return Arrays.stream(values())
				.filter(role -> role.authority().equals(authority))
				.findFirst();
	}

}
