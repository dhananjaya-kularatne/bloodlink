package com.bloodlink.hospital;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import com.bloodlink.auth.Role;
import com.bloodlink.user.AppUser;
import com.bloodlink.user.UserService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class HospitalService {

	private final HospitalRepository hospitals;

	private final UserService users;

	private final ApplicationEventPublisher events;

	HospitalService(HospitalRepository hospitals, UserService users, ApplicationEventPublisher events) {
		this.hospitals = hospitals;
		this.users = users;
		this.events = events;
	}

	@Transactional(readOnly = true)
	public List<Hospital> list() {
		return hospitals.findAllByOrderByNameAsc();
	}

	@Transactional
	public Hospital create(HospitalRequest request) {
		String name = request.name().strip();
		if (hospitals.existsByNameIgnoreCase(name)) {
			throw nameTaken();
		}
		return hospitals.save(new Hospital(name, request.district(), now()));
	}

	@Transactional
	public Hospital setActive(UUID id, boolean active) {
		Hospital hospital = get(id);
		if (hospital.isActive() != active) {
			hospital.setActive(active, now());
			events.publishEvent(new HospitalActiveChanged(id, active));
		}
		return hospital;
	}

	@Transactional(readOnly = true)
	public List<AppUser> members(UUID hospitalId) {
		get(hospitalId);
		return users.membersOf(hospitalId);
	}

	@Transactional
	public AppUser addMember(UUID hospitalId, String email, Role role) {
		get(hospitalId);
		return users.linkToHospital(email, hospitalId, role);
	}

	@Transactional
	public void removeMember(UUID hospitalId, UUID userId) {
		users.unlinkFromHospital(userId, hospitalId);
	}

	/** The hospital a hospital admin or staff member is linked to. */
	@Transactional(readOnly = true)
	public Hospital hospitalOf(AppUser user) {
		if (user.getHospitalId() == null) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN,
					"Your account isn't assigned to a hospital yet. Ask your hospital administrator to add you.");
		}
		return get(user.getHospitalId());
	}

	@Transactional
	public Hospital updateOwn(AppUser user, HospitalRequest request) {
		requireAdmin(user);
		Hospital hospital = activeHospitalOf(user);
		String name = request.name().strip();
		if (hospitals.existsByNameIgnoreCaseAndIdNot(name, hospital.getId())) {
			throw nameTaken();
		}
		hospital.updateDetails(name, request.district(), now());
		return hospital;
	}

	@Transactional(readOnly = true)
	public List<AppUser> ownMembers(AppUser admin) {
		requireAdmin(admin);
		return users.membersOf(hospitalOf(admin).getId());
	}

	@Transactional
	public AppUser addOwnMember(AppUser admin, String email, Role role) {
		requireAdmin(admin);
		Hospital hospital = activeHospitalOf(admin);
		if (email.strip().equalsIgnoreCase(admin.getEmail())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"You can't change your own role. Ask another administrator of your hospital or the platform administrator.");
		}
		return users.linkToHospital(email, hospital.getId(), role);
	}

	@Transactional
	public void removeOwnMember(AppUser admin, UUID userId) {
		requireAdmin(admin);
		activeHospitalOf(admin);
		users.unlinkFromOwnHospital(userId, admin);
	}

	@Transactional(readOnly = true)
	public Hospital get(UUID id) {
		return hospitals.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Hospital not found."));
	}

	/**
	 * Checks the role saved in BloodLink as well as the token's, so an admin changed to staff loses admin rights
	 * straight away instead of when their token expires.
	 */
	public void requireAdmin(AppUser user) {
		if (user.getHospitalRole() != Role.HOSPITAL_ADMIN) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only a hospital administrator can do this.");
		}
	}

	/** The user's hospital, if it is active: a deactivated hospital's staff can look but not change anything. */
	@Transactional(readOnly = true)
	public Hospital activeHospitalOf(AppUser user) {
		Hospital hospital = hospitalOf(user);
		if (!hospital.isActive()) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN,
					"Your hospital is deactivated. Please contact the platform administrator.");
		}
		return hospital;
	}

	private static ResponseStatusException nameTaken() {
		return new ResponseStatusException(HttpStatus.CONFLICT, "A hospital with this name already exists.");
	}

	// PostgreSQL keeps microseconds, so round to match what is stored.
	private static Instant now() {
		return Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}
