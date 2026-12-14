package com.bloodlink.hospital;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import com.bloodlink.user.AppUser;
import com.bloodlink.user.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class HospitalService {

	private final HospitalRepository hospitals;

	private final UserService users;

	HospitalService(HospitalRepository hospitals, UserService users) {
		this.hospitals = hospitals;
		this.users = users;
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
		hospital.setActive(active, now());
		return hospital;
	}

	@Transactional(readOnly = true)
	public List<AppUser> members(UUID hospitalId) {
		get(hospitalId);
		return users.membersOf(hospitalId);
	}

	@Transactional
	public AppUser addMember(UUID hospitalId, String email) {
		get(hospitalId);
		return users.linkToHospital(email, hospitalId);
	}

	@Transactional
	public void removeMember(UUID hospitalId, UUID userId) {
		users.unlinkFromHospital(userId, hospitalId);
	}

	@Transactional(readOnly = true)
	public Hospital get(UUID id) {
		return hospitals.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Hospital not found."));
	}

	private static ResponseStatusException nameTaken() {
		return new ResponseStatusException(HttpStatus.CONFLICT, "A hospital with this name already exists.");
	}

	// PostgreSQL keeps microseconds, so round to match what is stored.
	private static Instant now() {
		return Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}
