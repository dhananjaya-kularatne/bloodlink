package com.bloodlink.user;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.bloodlink.auth.IamRoles;
import com.bloodlink.auth.IamUsers;
import com.bloodlink.auth.Role;
import org.springframework.context.ApplicationEventPublisher;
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

	private final IamRoles iamRoles;

	private final IamUsers iamUsers;

	private final ApplicationEventPublisher events;

	// Users whose username we already asked Choreo IAM for since the server started.
	private final Set<String> usernameLookups = ConcurrentHashMap.newKeySet();

	UserService(AppUserRepository users, TransactionTemplate transaction, IamRoles iamRoles, IamUsers iamUsers,
			ApplicationEventPublisher events) {
		this.users = users;
		this.transaction = transaction;
		this.iamRoles = iamRoles;
		this.iamUsers = iamUsers;
		this.events = events;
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

	/**
	 * Gives the account with this email a hospital role in Choreo IAM and links it to the hospital.
	 * The person must have signed in to BloodLink once.
	 */
	@Transactional
	public AppUser linkToHospital(String email, UUID hospitalId, Role role) {
		List<AppUser> matches = users.findByEmailIgnoreCase(email.strip()).stream()
				.filter(user -> !user.isPlatformAdmin())
				.toList();
		if (matches.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND,
					"No BloodLink account uses this email. Ask them to sign up and sign in to BloodLink first.");
		}
		if (matches.size() > 1) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "More than one account uses this email.");
		}
		AppUser user = matches.getFirst();
		if (user.getHospitalId() != null && !user.getHospitalId().equals(hospitalId)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"This account belongs to another hospital. It must be removed there first.");
		}
		// Otherwise anyone could sign up with a staff member's email and receive their role.
		if (!hospitalId.equals(user.getHospitalId()) && !user.isEmailVerified()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"This account's email isn't verified yet. Ask them to verify it, then sign in to BloodLink again.");
		}
		Role oldRole = user.getHospitalRole();
		if (oldRole != role) {
			iamRoles.assign(user.getIamSubject(), role);
			if (oldRole != null) {
				iamRoles.remove(user.getIamSubject(), oldRole);
			}
		}
		if (oldRole != role || !hospitalId.equals(user.getHospitalId())) {
			user.joinHospital(hospitalId, role, now());
		}
		if (oldRole == null) {
			events.publishEvent(new HospitalRoleChanged(user.getId()));
		}
		return user;
	}

	@Transactional
	public void unlinkFromHospital(UUID userId, UUID hospitalId) {
		leave(memberOf(userId, hospitalId));
	}

	/** Removes a member for a hospital admin, who can remove anyone at their hospital except themselves. */
	@Transactional
	public void unlinkFromOwnHospital(UUID userId, AppUser admin) {
		if (userId.equals(admin.getId())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"You can't remove yourself. Ask another administrator of your hospital or the platform administrator.");
		}
		leave(memberOf(userId, admin.getHospitalId()));
	}

	// Takes the hospital role away in Choreo IAM too, so they lose access at their next sign-in.
	private void leave(AppUser user) {
		if (user.getHospitalRole() != null) {
			iamRoles.remove(user.getIamSubject(), user.getHospitalRole());
		}
		user.leaveHospital(now());
		events.publishEvent(new HospitalRoleChanged(user.getId()));
	}

	private AppUser memberOf(UUID userId, UUID hospitalId) {
		return users.findById(userId)
				.filter(found -> hospitalId.equals(found.getHospitalId()))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"This account doesn't belong to this hospital."));
	}

	private AppUser findOrCreate(Jwt jwt) {
		AppUser user = findOrCreateFromToken(jwt);
		// Asked once per server run, so an unreachable Choreo IAM doesn't slow every request.
		if (user.getUsername() == null && usernameLookups.add(user.getIamSubject())) {
			iamUsers.username(user.getIamSubject()).ifPresent(username -> user.setUsername(username, now()));
		}
		return user;
	}

	private AppUser findOrCreateFromToken(Jwt jwt) {
		IamProfile profile = IamProfile.from(jwt);
		Instant now = now();
		return users.findByIamSubject(jwt.getSubject())
				.map(user -> {
					Role before = user.getHospitalRole();
					user.updateProfile(profile, now);
					// A role changed in the Choreo console also changes who can be matched.
					if ((before == null) != (user.getHospitalRole() == null)) {
						events.publishEvent(new HospitalRoleChanged(user.getId()));
					}
					return user;
				})
				.orElseGet(() -> users.saveAndFlush(new AppUser(jwt.getSubject(), profile, now)));
	}

	// PostgreSQL keeps microseconds, so round to match what is stored.
	private static Instant now() {
		return Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}
