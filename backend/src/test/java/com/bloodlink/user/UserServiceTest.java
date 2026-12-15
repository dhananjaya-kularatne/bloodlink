package com.bloodlink.user;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.bloodlink.TestcontainersConfiguration;
import com.bloodlink.auth.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class UserServiceTest {

	private static final String SUBJECT = "01a273bd-fa57-7dda-be30-32b6f0a5378c";

	@Autowired
	private UserService userService;

	@Autowired
	private AppUserRepository users;

	@Autowired
	private JdbcTemplate jdbc;

	// CASCADE also clears rows that point at users, such as donor profiles left by other test classes.
	@BeforeEach
	void emptyTables() {
		jdbc.execute("TRUNCATE hospital, app_user CASCADE");
	}

	@Test
	void firstCallSavesTheUserWithTrimmedNames() {
		AppUser user = userService.syncFromToken(token("colombo.admin@example.com", "Colombo", " Admin"));

		assertThat(user.getId()).isNotNull();
		assertThat(user.getIamSubject()).isEqualTo(SUBJECT);
		assertThat(user.getEmail()).isEqualTo("colombo.admin@example.com");
		assertThat(user.getGivenName()).isEqualTo("Colombo");
		assertThat(user.getFamilyName()).isEqualTo("Admin");
		assertThat(users.count()).isEqualTo(1);
	}

	@Test
	void laterCallsReuseTheSameUser() {
		AppUser first = userService.syncFromToken(token("colombo.admin@example.com", "Colombo", "Admin"));
		AppUser second = userService.syncFromToken(token("colombo.admin@example.com", "Colombo", "Admin"));

		assertThat(second.getId()).isEqualTo(first.getId());
		assertThat(second.getUpdatedAt()).isEqualTo(first.getUpdatedAt());
		assertThat(users.count()).isEqualTo(1);
	}

	@Test
	void profileChangesInIamAreSaved() {
		AppUser first = userService.syncFromToken(token("old@example.com", "Colombo", "Admin"));
		userService.syncFromToken(token("new@example.com", "Colombo", "Admin"));

		AppUser saved = users.findById(first.getId()).orElseThrow();
		assertThat(saved.getEmail()).isEqualTo("new@example.com");
		assertThat(saved.getUpdatedAt()).isAfterOrEqualTo(first.getUpdatedAt());
	}

	@Test
	void missingOrBlankClaimsAreStoredAsNull() {
		AppUser user = userService.syncFromToken(token(null, "  ", null));

		assertThat(user.getEmail()).isNull();
		assertThat(user.getGivenName()).isNull();
		assertThat(user.getFamilyName()).isNull();
	}

	@Test
	void hospitalRoleFollowsTheLatestToken() {
		AppUser user = userService.syncFromToken(token("staff@example.com", List.of("hospital_staff")));
		assertThat(user.getHospitalRole()).isEqualTo(Role.HOSPITAL_STAFF);

		userService.syncFromToken(token("staff@example.com", List.of("hospital_staff", "hospital_admin")));
		assertThat(users.findById(user.getId()).orElseThrow().getHospitalRole()).isEqualTo(Role.HOSPITAL_ADMIN);

		userService.syncFromToken(token("staff@example.com", List.of()));
		assertThat(users.findById(user.getId()).orElseThrow().getHospitalRole()).isNull();
	}

	@Test
	void platformAdminsAndDonorsHaveNoHospitalRole() {
		assertThat(userService.syncFromToken(token("pa@example.com", List.of("platform_admin"))).getHospitalRole())
				.isNull();
	}

	private static Jwt token(String email, List<String> roles) {
		return Jwt.withTokenValue("token").header("alg", "RS256").subject(SUBJECT)
				.claim("email", email)
				.claim("roles", roles)
				.build();
	}

	private static Jwt token(String email, String givenName, String familyName) {
		Jwt.Builder builder = Jwt.withTokenValue("token").header("alg", "RS256").subject(SUBJECT);
		if (email != null) {
			builder.claim("email", email);
		}
		if (givenName != null) {
			builder.claim("given_name", givenName);
		}
		if (familyName != null) {
			builder.claim("family_name", familyName);
		}
		return builder.build();
	}

}
