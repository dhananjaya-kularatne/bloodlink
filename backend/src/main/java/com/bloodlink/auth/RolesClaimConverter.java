package com.bloodlink.auth;

import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

/** Turns the token's roles claim into authorities; no staff role means donor. */
public class RolesClaimConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

	static final String ROLES_CLAIM = "roles";

	@Override
	public Collection<GrantedAuthority> convert(Jwt jwt) {
		Set<Role> roles = EnumSet.noneOf(Role.class);
		for (String value : claimValues(jwt.getClaims().get(ROLES_CLAIM))) {
			Role.fromClaim(value).ifPresent(roles::add);
		}
		if (roles.isEmpty()) {
			roles.add(Role.DONOR);
		}
		return roles.stream()
				.map(role -> (GrantedAuthority) new SimpleGrantedAuthority(role.authority()))
				.toList();
	}

	// Choreo IAM sends a list, but accept a space- or comma-separated string too.
	private static List<String> claimValues(Object claim) {
		if (claim instanceof Collection<?> values) {
			return values.stream().map(String::valueOf).toList();
		}
		return Optional.ofNullable(claim)
				.map(value -> List.of(String.valueOf(value).split("[\\s,]+")))
				.orElse(List.of());
	}

}
