package com.bloodlink.request;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import com.bloodlink.donor.DonorService;
import com.bloodlink.hospital.HospitalService;
import com.bloodlink.matching.MatchStatus;
import com.bloodlink.matching.RequestMatch;
import com.bloodlink.matching.RequestMatchRepository;
import com.bloodlink.user.AppUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** What a hospital records once a request plays out: donations, and closing the request. */
@Service
class RequestOutcomeService {

	private final BloodRequestService requestService;

	private final RequestMatchRepository matches;

	private final DonorService donors;

	private final HospitalService hospitals;

	private final Clock clock;

	RequestOutcomeService(BloodRequestService requestService, RequestMatchRepository matches, DonorService donors,
			HospitalService hospitals, Clock clock) {
		this.requestService = requestService;
		this.matches = matches;
		this.donors = donors;
		this.hospitals = hospitals;
		this.clock = clock;
	}

	/** Confirms that an accepted donor gave blood today, which also starts their four-month wait. */
	@Transactional
	DonorMatchView markDonated(AppUser user, UUID requestId, UUID matchId) {
		BloodRequest request = requestService.ownRequest(user, requestId);
		RequestMatch match = matches.findByIdAndRequestId(matchId, requestId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Match not found."));
		// Expired or fulfilled requests still allow it: the donor may have come on the last day.
		if (request.getStatus() == RequestStatus.CANCELLED) {
			throw conflict("This request was cancelled.");
		}
		if (match.getStatus() == MatchStatus.DONATED) {
			throw conflict("This donation is already recorded.");
		}
		if (match.getStatus() != MatchStatus.ACCEPTED) {
			throw conflict("Only a donor who accepted can be marked as donated.");
		}
		LocalDate today = LocalDate.now(clock);
		match.markDonated(today);
		donors.recordDonation(match.getDonorId(), today);
		return requestService.matchedDonors(user, requestId).stream()
				.filter(view -> view.id().equals(matchId))
				.findFirst()
				.orElseThrow();
	}

	@Transactional
	BloodRequestResponse fulfil(AppUser user, UUID requestId) {
		openRequest(user, requestId, "Only an open request can be marked fulfilled.").fulfil(now());
		return requestService.getOwn(user, requestId);
	}

	@Transactional
	BloodRequestResponse cancel(AppUser user, UUID requestId) {
		hospitals.requireAdmin(user);
		openRequest(user, requestId, "Only an open request can be cancelled.").cancel(now());
		return requestService.getOwn(user, requestId);
	}

	// Recording a donation stays allowed after deactivation; it starts the donor's wait.
	private BloodRequest openRequest(AppUser user, UUID requestId, String notOpen) {
		BloodRequest request = requestService.ownRequestToChange(user, requestId);
		if (!request.isOpen()) {
			throw conflict(notOpen);
		}
		return request;
	}

	private Instant now() {
		return Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
	}

	private static ResponseStatusException conflict(String detail) {
		return new ResponseStatusException(HttpStatus.CONFLICT, detail);
	}

}
