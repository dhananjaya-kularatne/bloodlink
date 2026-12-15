package com.bloodlink.user;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.bloodlink.auth.Role;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserService {

	private final AppUserRepository users;

	private final TransactionTemplate transaction;

	UserService(AppUserRepository users, TransactionTemplate transaction) {
		this.users = users;
		this.transaction = transaction;
	}

	/** Returns the signed-in user, saving them on their first API call. */
	public AppUser syncFromToken(Jwt jwt) {
		try {
			return transaction.execute(status -> findOrCreate(jwt));
		}
		catch (DataIntegrityViolationException sameUserCreatedMeanwhile) {
			// Two first requests raced; the other one saved the row, so read it.
			return transaction.execute(status -> findOrCreate(jwt));
		}
	}

	@Transactional(readOnly = true)
	public List<AppUser> membersOf(UUID hospitalId) {
		return users.findByHospitalIdOrderByGivenNameAscFamilyNameAsc(hospitalId);
	}

	/** Links the hospital admin or staff account with this email. The person must have signed in once. */
	@Transactional
	public AppUser linkToHospital(String email, UUID hospitalId) {
		return link(email, hospitalId, Set.of(Role.HOSPITAL_ADMIN, Role.HOSPITAL_STAFF),
				"No hospital account uses this email. Give them a hospital role in Choreo, then ask them to sign in to BloodLink once.");
	}

	// Only accounts whose latest sign-in had one of these roles count, so donors can't be linked or found.
	private AppUser link(String email, UUID hospitalId, Set<Role> roles, String notFound) {
		List<AppUser> matches = users.findByEmailIgnoreCase(email.strip()).stream()
				.filter(user -> user.getHospitalRole() != null && roles.contains(user.getHospitalRole()))
				.toList();
		if (matches.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, notFound);
		}
		if (matches.size() > 1) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "More than one account uses this email.");
		}
		AppUser user = matches.getFirst();
		if (user.getHospitalId() != null && !user.getHospitalId().equals(hospitalId)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"This account is linked to another hospital. Remove it there first.");
		}
		user.assignHospital(hospitalId, now());
		return user;
	}

	@Transactional
	public void unlinkFromHospital(UUID userId, UUID hospitalId) {
		AppUser user = users.findById(userId)
				.filter(found -> hospitalId.equals(found.getHospitalId()))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"This account is not linked to this hospital."));
		user.assignHospital(null, now());
	}

	private AppUser findOrCreate(Jwt jwt) {
		IamProfile profile = IamProfile.from(jwt);
		Instant now = now();
		return users.findByIamSubject(jwt.getSubject())
				.map(user -> {
					user.updateProfile(profile, now);
					return user;
				})
				.orElseGet(() -> users.saveAndFlush(new AppUser(jwt.getSubject(), profile, now)));
	}

	// PostgreSQL keeps microseconds, so round to match what is stored.
	private static Instant now() {
		return Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}
