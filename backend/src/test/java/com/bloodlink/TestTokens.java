package com.bloodlink;

import java.util.List;

import com.bloodlink.auth.RolesClaimConverter;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

/** Signed-in test requests whose roles go through the same converter as real tokens. */
public final class TestTokens {

	private TestTokens() {
	}

	public static RequestPostProcessor platformAdmin(String subject) {
		return user(subject, "platform_admin");
	}

	public static RequestPostProcessor hospitalAdmin(String subject) {
		return user(subject, "hospital_admin");
	}

	public static RequestPostProcessor hospitalStaff(String subject) {
		return user(subject, "hospital_staff");
	}

	public static RequestPostProcessor donor(String subject) {
		return user(subject, null);
	}

	/** A donor whose account has an email but no name. */
	public static RequestPostProcessor unnamedDonor(String subject) {
		return jwt().jwt(builder -> builder.subject(subject).claim("email", subject + "@example.com")
				.claim("email_verified", true))
				.authorities(new RolesClaimConverter());
	}

	/** A donor who signed up but hasn't verified their email. */
	public static RequestPostProcessor unverifiedDonor(String subject) {
		return jwt().jwt(builder -> builder.subject(subject).claim("email", subject + "@example.com")
				.claim("email_verified", false).claim("given_name", subject))
				.authorities(new RolesClaimConverter());
	}

	private static RequestPostProcessor user(String subject, String role) {
		return jwt()
				.jwt(builder -> {
					builder.subject(subject)
							.claim("email", subject + "@example.com")
							.claim("email_verified", true)
							.claim("given_name", subject);
					if (role != null) {
						builder.claim("roles", List.of(role));
					}
				})
				.authorities(new RolesClaimConverter());
	}

}
