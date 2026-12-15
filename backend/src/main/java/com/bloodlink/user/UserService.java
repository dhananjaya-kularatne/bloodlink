package com.bloodlink.user;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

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
		List<AppUser> matches = users.findByEmailIgnoreCase(email.strip()).stream()
				.filter(user -> user.getHospitalRole() != null)
				.toList();
		if (matches.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND,
					"No hospital account uses this email. They need a hospital admin or staff role and must sign in to BloodLink once.");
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
		memberOf(userId, hospitalId).assignHospital(null, now());
	}

	/** Removes a member for a hospital admin, who can remove anyone at their hospital except themselves. */
	@Transactional
	public void unlinkFromOwnHospital(UUID userId, AppUser admin) {
		if (userId.equals(admin.getId())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"You can't remove yourself. Ask another admin of your hospital or the platform admin.");
		}
		memberOf(userId, admin.getHospitalId()).assignHospital(null, now());
	}

	private AppUser memberOf(UUID userId, UUID hospitalId) {
		return users.findById(userId)
				.filter(found -> hospitalId.equals(found.getHospitalId()))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"This account is not linked to this hospital."));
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
