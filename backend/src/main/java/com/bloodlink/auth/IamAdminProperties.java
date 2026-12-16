package com.bloodlink.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** The Choreo IAM machine app that lets the backend change roles. Blank until it is set up. */
@ConfigurationProperties("bloodlink.iam.admin")
public record IamAdminProperties(String clientId, String clientSecret, String scope) {

	boolean configured() {
		return clientId != null && !clientId.isBlank() && clientSecret != null && !clientSecret.isBlank();
	}

}
