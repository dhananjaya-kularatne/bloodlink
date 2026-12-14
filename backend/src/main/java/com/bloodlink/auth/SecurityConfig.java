package com.bloodlink.auth;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/** Every API call must carry a Choreo IAM access token as a Bearer token. */
@Configuration
@EnableMethodSecurity
class SecurityConfig {

	@Bean
	SecurityFilterChain apiSecurity(HttpSecurity http, ProblemAuthErrorHandler errors) throws Exception {
		http
				// Tokens, not cookies, prove who is calling, so CSRF protection is not needed.
				.csrf(csrf -> csrf.disable())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(requests -> requests
						.requestMatchers("/error").permitAll()
						.requestMatchers("/api/**").authenticated()
						.anyRequest().denyAll())
				.oauth2ResourceServer(resourceServer -> resourceServer
						.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
						.authenticationEntryPoint(errors)
						.accessDeniedHandler(errors))
				.exceptionHandling(exceptions -> exceptions
						.authenticationEntryPoint(errors)
						.accessDeniedHandler(errors));
		return http.build();
	}

	@Bean
	JwtDecoder jwtDecoder(IamProperties iam) {
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(iam.jwkSetUri())
				// AccessTokenValidator checks the type instead, because it must accept at+jwt.
				.validateType(false)
				.build();
		decoder.setJwtValidator(AccessTokenValidator.create(iam));
		return decoder;
	}

	private static JwtAuthenticationConverter jwtAuthenticationConverter() {
		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(new RolesClaimConverter());
		return converter;
	}

}
