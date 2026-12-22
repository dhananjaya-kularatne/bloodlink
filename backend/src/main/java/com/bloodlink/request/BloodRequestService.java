package com.bloodlink.request;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.bloodlink.hospital.Hospital;
import com.bloodlink.hospital.HospitalService;
import com.bloodlink.matching.DonorMatcher;
import com.bloodlink.user.AppUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BloodRequestService {

	private final BloodRequestRepository requests;

	private final HospitalService hospitals;

	private final DonorMatcher matcher;

	private final RequestExpiry expiry;

	private final Clock clock;

	BloodRequestService(BloodRequestRepository requests, HospitalService hospitals, DonorMatcher matcher,
			RequestExpiry expiry, Clock clock) {
		this.requests = requests;
		this.hospitals = hospitals;
		this.matcher = matcher;
		this.expiry = expiry;
		this.clock = clock;
	}

	/**
	 * Posts a request for the user's own hospital (never one named by the client) and matches donors in the
	 * hospital's district.
	 */
	@Transactional
	public BloodRequestResponse create(AppUser user, NewBloodRequest form) {
		Hospital hospital = hospitals.activeHospitalOf(user);
		if (form.neededBy().isBefore(LocalDate.now(clock))) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Needed-by date can't be in the past.");
		}
		BloodRequest request = requests.save(new BloodRequest(hospital.getId(), user.getId(), form, now()));
		int matched = matcher.matchDonors(request.getId(), request.getBloodGroup(), hospital.getDistrict());
		return BloodRequestResponse.of(request, matched);
	}

	// Not read-only: overdue requests are marked expired first.
	@Transactional
	public List<BloodRequestResponse> listOwn(AppUser user) {
		expiry.expireOverdue();
		List<BloodRequest> own = requests.findByHospitalIdOrderByCreatedAtDesc(hospitals.hospitalOf(user).getId());
		Map<UUID, Integer> counts = matcher.matchCounts(own.stream().map(BloodRequest::getId).toList());
		return own.stream().sorted(RequestOrder.HOSPITAL)
				.map(request -> BloodRequestResponse.of(request, counts.get(request.getId())))
				.toList();
	}

	// Another hospital's request looks the same as a missing one, so IDs reveal nothing.
	@Transactional
	public BloodRequestResponse getOwn(AppUser user, UUID id) {
		return BloodRequestResponse.of(ownRequest(user, id), matcher.matchCounts(List.of(id)).get(id));
	}

	BloodRequest ownRequest(AppUser user, UUID id) {
		return ownRequestOf(hospitals.hospitalOf(user), id);
	}

	/** Like ownRequest, for changing it: refused while the hospital is deactivated. */
	BloodRequest ownRequestToChange(AppUser user, UUID id) {
		return ownRequestOf(hospitals.activeHospitalOf(user), id);
	}

	private BloodRequest ownRequestOf(Hospital hospital, UUID id) {
		expiry.expireOverdue();
		return requests.findByIdAndHospitalId(id, hospital.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Blood request not found."));
	}

	/** The donors matched to one of the user's own hospital's requests; contact details only after acceptance. */
	@Transactional
	public List<DonorMatchView> matchedDonors(AppUser user, UUID requestId) {
		ownRequest(user, requestId);
		return requests.findMatchContacts(requestId).stream().map(MatchContactRow::toView).toList();
	}

	/** The requests this donor was matched to; empty if they have no profile yet. */
	@Transactional
	public List<MatchedRequestResponse> matchesOf(AppUser donor) {
		expiry.expireOverdue();
		return requests.findMatchesOfDonor(donor.getId()).stream().sorted(RequestOrder.DONOR).toList();
	}

	@Transactional(readOnly = true)
	public List<DonationResponse> donationsOf(AppUser donor) {
		return requests.findDonationsOf(donor.getId());
	}

	// PostgreSQL keeps microseconds, so round to match what is stored.
	private Instant now() {
		return Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
	}

}
