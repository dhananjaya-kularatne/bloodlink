package com.bloodlink.auth;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Choreo IAM settings: the token issuer, its signing keys and our client ID. */
@Validated
@ConfigurationProperties("bloodlink.iam")
public record IamProperties(
		@NotBlank String issuer,
		@NotBlank String jwkSetUri,
		@NotBlank String clientId) {
}
