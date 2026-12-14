package com.bloodlink.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Collection;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

class RolesClaimConverterTest {

	private final RolesClaimConverter converter = new RolesClaimConverter();

	@Test
	void mapsEachStaffRoleToItsAuthority() {
		assertThat(authorities(List.of("platform_admin"))).containsExactly("ROLE_PLATFORM_ADMIN");
		assertThat(authorities(List.of("hospital_admin"))).containsExactly("ROLE_HOSPITAL_ADMIN");
		assertThat(authorities(List.of("hospital_staff"))).containsExactly("ROLE_HOSPITAL_STAFF");
	}

	@Test
	void userWithoutRolesIsDonor() {
		assertThat(authorities(null)).containsExactly("ROLE_DONOR");
		assertThat(authorities(List.of())).containsExactly("ROLE_DONOR");
	}

	@Test
	void ignoresUnknownRoles() {
		assertThat(authorities(List.of("hospital_staff", "superuser"))).containsExactly("ROLE_HOSPITAL_STAFF");
		assertThat(authorities(List.of("superuser"))).containsExactly("ROLE_DONOR");
	}

	@Test
	void donorCannotBeClaimedFromToken() {
		assertThat(authorities(List.of("donor", "hospital_admin"))).containsExactly("ROLE_HOSPITAL_ADMIN");
	}

	@Test
	void acceptsRolesAsOneString() {
		assertThat(authorities("hospital_admin hospital_staff"))
				.containsExactlyInAnyOrder("ROLE_HOSPITAL_ADMIN", "ROLE_HOSPITAL_STAFF");
	}

	private List<String> authorities(Object rolesClaim) {
		Jwt.Builder builder = Jwt.withTokenValue("token").header("alg", "RS256").subject("user-1");
		if (rolesClaim != null) {
			builder.claim("roles", rolesClaim);
		}
		Collection<GrantedAuthority> result = converter.convert(builder.build());
		return result.stream().map(GrantedAuthority::getAuthority).toList();
	}

}
