package com.bloodlink.hospital;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class HospitalService {

	private final HospitalRepository hospitals;

	HospitalService(HospitalRepository hospitals) {
		this.hospitals = hospitals;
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
