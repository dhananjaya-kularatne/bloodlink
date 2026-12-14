package com.bloodlink.user;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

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

	private AppUser findOrCreate(Jwt jwt) {
		IamProfile profile = IamProfile.from(jwt);
		// PostgreSQL keeps microseconds, so round to match what is stored.
		Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
		return users.findByIamSubject(jwt.getSubject())
				.map(user -> {
					user.updateProfile(profile, now);
					return user;
				})
				.orElseGet(() -> users.saveAndFlush(new AppUser(jwt.getSubject(), profile, now)));
	}

}
