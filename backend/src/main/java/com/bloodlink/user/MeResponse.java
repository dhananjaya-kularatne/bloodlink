package com.bloodlink.user;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.bloodlink.auth.Role;
import org.springframework.security.core.GrantedAuthority;

/** The signed-in user as the frontend sees them. */
public record MeResponse(UUID id, String username, String email, String givenName, String familyName,
		List<String> roles, UUID hospitalId) {

	static MeResponse of(AppUser user, Collection<? extends GrantedAuthority> authorities) {
		List<String> roles = authorities.stream()
				.map(GrantedAuthority::getAuthority)
				.map(Role::fromAuthority)
				.flatMap(Optional::stream)
				.map(Role::claimValue)
				.sorted()
				.toList();
		return new MeResponse(user.getId(), user.getUsername(), user.getEmail(), user.getGivenName(),
				user.getFamilyName(), roles,
				user.getHospitalId());
	}

}
