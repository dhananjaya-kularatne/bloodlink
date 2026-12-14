package com.bloodlink.matching;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.bloodlink.common.BloodGroup;
import com.bloodlink.common.District;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Pairs donors with requests and records each pair as a PENDING match. */
@Service
public class DonorMatcher {

	static final int MIN_AGE = 18;

	static final int MAX_AGE = 60;

	public static final int MONTHS_BETWEEN_DONATIONS = 4;

	private final EligibleDonorRepository donors;

	private final RequestMatchRepository matches;

	private final Clock clock;

	DonorMatcher(EligibleDonorRepository donors, RequestMatchRepository matches, Clock clock) {
		this.donors = donors;
		this.matches = matches;
		this.clock = clock;
	}

	/**
	 * Matches donors who are compatible, in the hospital's district, available, last gave blood at least four
	 * months ago (or never) and are 18 to 60 years old. Returns how many were matched.
	 */
	@Transactional
	public int matchDonors(UUID requestId, BloodGroup patientGroup, District district) {
		LocalDate today = LocalDate.now(clock);
		List<UUID> donorIds = donors.findEligible(
				BloodCompatibility.donorsFor(patientGroup),
				district,
				today.minusMonths(MONTHS_BETWEEN_DONATIONS),
				// At least 18 today: born on or before this date.
				today.minusYears(MIN_AGE),
				// Not yet 61 today: born after this date.
				today.minusYears(MAX_AGE + 1));
		Instant now = now();
		matches.saveAll(donorIds.stream().map(donorId -> new RequestMatch(requestId, donorId, now)).toList());
		return donorIds.size();
	}

	/**
	 * The other way round: after a donor saves their profile or becomes available, matches them to requests that
	 * are already open, by the same rules. Returns how many new matches were made.
	 */
	@Transactional
	public int matchToOpenRequests(UUID donorProfileId) {
		LocalDate today = LocalDate.now(clock);
		return donors.findIfEligible(donorProfileId,
				today.minusMonths(MONTHS_BETWEEN_DONATIONS),
				today.minusYears(MIN_AGE),
				today.minusYears(MAX_AGE + 1))
			.map(donor -> {
				List<UUID> requestIds = donors.findOpenRequestsFor(donor.getId(), donor.getDistrict(),
						BloodCompatibility.recipientsOf(donor.getBloodGroup()), today);
				Instant now = now();
				matches.saveAll(requestIds.stream().map(id -> new RequestMatch(id, donor.getId(), now)).toList());
				return requestIds.size();
			})
			.orElse(0);
	}

	/** How many donors each request was matched to; requests with none map to 0. */
	@Transactional(readOnly = true)
	public Map<UUID, Integer> matchCounts(Collection<UUID> requestIds) {
		Map<UUID, Integer> counts = new HashMap<>();
		requestIds.forEach(id -> counts.put(id, 0));
		if (!requestIds.isEmpty()) {
			for (Object[] row : matches.countByRequestIds(requestIds)) {
				counts.put((UUID) row[0], ((Long) row[1]).intValue());
			}
		}
		return counts;
	}

	// PostgreSQL keeps microseconds, so round to match what is stored.
	private Instant now() {
		return Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
	}

}
