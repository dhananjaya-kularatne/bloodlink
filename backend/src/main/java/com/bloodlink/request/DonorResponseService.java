package com.bloodlink.request;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import com.bloodlink.donor.DonorProfile;
import com.bloodlink.donor.DonorService;
import com.bloodlink.matching.DonorMatcher;
import com.bloodlink.matching.MatchStatus;
import com.bloodlink.matching.RequestMatch;
import com.bloodlink.matching.RequestMatchRepository;
import com.bloodlink.user.AppUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** A donor's answer to a request they were matched to. */
@Service
public class DonorResponseService {

	private final RequestMatchRepository matches;

	private final BloodRequestRepository requests;

	private final BloodRequestService requestService;

	private final DonorService donors;

	private final RequestExpiry expiry;

	private final Clock clock;

	DonorResponseService(RequestMatchRepository matches, BloodRequestRepository requests,
			BloodRequestService requestService, DonorService donors, RequestExpiry expiry, Clock clock) {
		this.matches = matches;
		this.requests = requests;
		this.requestService = requestService;
		this.donors = donors;
		this.expiry = expiry;
		this.clock = clock;
	}

	/** Accepts or declines one of the donor's own pending matches, while its request is still open. */
	@Transactional
	public MatchedRequestResponse respond(AppUser donor, UUID matchId, boolean accept) {
		expiry.expireOverdue();
		// Another donor's match looks the same as a missing one.
		RequestMatch match = matches.findOwnMatch(matchId, donor.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Match not found."));
		BloodRequest request = requests.findById(match.getRequestId()).orElseThrow();
		if (!request.isOpen()) {
			throw conflict("This request is no longer open.");
		}
		if (match.getStatus() != MatchStatus.PENDING) {
			throw conflict("You have already answered this request.");
		}
		if (accept && donatedRecently(donors.profileOf(donor))) {
			throw conflict("You gave blood less than " + DonorMatcher.MONTHS_BETWEEN_DONATIONS
					+ " months ago, so you can't accept requests yet.");
		}
		match.respond(accept, Instant.now(clock).truncatedTo(ChronoUnit.MICROS));
		return requestService.matchesOf(donor).stream()
				.filter(view -> view.id().equals(matchId))
				.findFirst()
				.orElseThrow();
	}

	// A donation confirmed elsewhere since the match was made blocks accepting.
	private boolean donatedRecently(DonorProfile profile) {
		LocalDate last = profile.getLastDonationDate();
		return last != null
				&& last.isAfter(LocalDate.now(clock).minusMonths(DonorMatcher.MONTHS_BETWEEN_DONATIONS));
	}

	private static ResponseStatusException conflict(String detail) {
		return new ResponseStatusException(HttpStatus.CONFLICT, detail);
	}

}
