package com.bloodlink.auth;

import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.JwtValidators;

/** Checks run after the signature: at+jwt type, our issuer, our client ID, not expired. */
final class AccessTokenValidator {

	private AccessTokenValidator() {
	}

	static OAuth2TokenValidator<Jwt> create(IamProperties iam) {
		return new DelegatingOAuth2TokenValidator<>(
				JwtValidators.createAtJwtValidator()
						.issuer(iam.issuer())
						.audience(iam.clientId())
						.clientId(iam.clientId())
						.build(),
				new JwtTimestampValidator());
	}

}
