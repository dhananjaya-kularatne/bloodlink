package com.bloodlink.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;

class AccessTokenValidatorTest {

	private static final String ISSUER = "https://iam.test.example";

	private static final String CLIENT_ID = "test-client";

	private final OAuth2TokenValidator<Jwt> validator = AccessTokenValidator
			.create(new IamProperties(ISSUER, ISSUER + "/oauth2/jwks", CLIENT_ID));

	@Test
	void acceptsAccessTokenLikeChoreoIamIssues() {
		assertThat(isValid(token -> {
		})).isTrue();
	}

	@Test
	void rejectsIdTokenType() {
		assertThat(isValid(token -> token.header("typ", "JWT"))).isFalse();
	}

	@Test
	void rejectsOtherIssuer() {
		assertThat(isValid(token -> token.issuer("https://evil.example"))).isFalse();
	}

	@Test
	void rejectsTokenForAnotherApp() {
		assertThat(isValid(token -> token.audience(List.of("other-app")))).isFalse();
		assertThat(isValid(token -> token.claim("client_id", "other-app"))).isFalse();
	}

	@Test
	void rejectsExpiredToken() {
		Instant past = Instant.now().minusSeconds(7200);
		assertThat(isValid(token -> token.issuedAt(past).notBefore(past).expiresAt(past.plusSeconds(3600))))
				.isFalse();
	}

	// Starts from a valid token shaped like a real one, then applies one change.
	private boolean isValid(Consumer<Jwt.Builder> change) {
		Instant now = Instant.now();
		Jwt.Builder token = Jwt.withTokenValue("token")
				.header("alg", "RS256")
				.header("typ", "at+jwt")
				.issuer(ISSUER)
				.audience(List.of(CLIENT_ID))
				.claim("client_id", CLIENT_ID)
				.subject("01a273bd-fa57-7dda-be30-32b6f0a5378c")
				.claim("jti", "token-1")
				.issuedAt(now)
				.notBefore(now)
				.expiresAt(now.plusSeconds(3600));
		change.accept(token);
		return !validator.validate(token.build()).hasErrors();
	}

}
