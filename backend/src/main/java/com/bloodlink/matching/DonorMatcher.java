package com.bloodlink.matching;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.bloodlink.common.BloodGroup;
import com.bloodlink.common.District;
import com.bloodlink.donor.DonorProfile;
import com.bloodlink.hospital.HospitalActiveChanged;
import org.springframework.context.event.EventListener;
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
				requestId,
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
	 * The other way round, after a donor's profile or availability changes: withdraws unanswered matches on open
	 * requests they no longer fit, then matches them to open requests they now fit, by the same rules.
	 */
	@Transactional
	public void refreshMatches(UUID donorProfileId) {
		LocalDate today = LocalDate.now(clock);
		Optional<DonorProfile> eligible = donors.findIfEligible(donorProfileId,
				today.minusMonths(MONTHS_BETWEEN_DONATIONS),
				today.minusYears(MIN_AGE),
				today.minusYears(MAX_AGE + 1));
		if (eligible.isEmpty()) {
			matches.deletePendingOnOpenRequests(donorProfileId);
			return;
		}
		DonorProfile donor = eligible.get();
		Set<BloodGroup> patientGroups = BloodCompatibility.recipientsOf(donor.getBloodGroup());
		matches.deletePendingThatNoLongerFit(donor.getId(), donor.getDistrict(), patientGroups);
		List<UUID> requestIds = donors.findOpenRequestsFor(donor.getId(), donor.getDistrict(), patientGroups, today);
		Instant now = now();
		matches.saveAll(requestIds.stream().map(id -> new RequestMatch(id, donor.getId(), now)).toList());
	}

	// A deactivated hospital's requests stop reaching donors; activating it matches them again.
	@EventListener
	@Transactional
	void onHospitalActiveChanged(HospitalActiveChanged event) {
		if (!event.active()) {
			matches.deletePendingOnHospitalRequests(event.hospitalId());
			return;
		}
		for (Object[] row : donors.findOpenRequestsOf(event.hospitalId(), LocalDate.now(clock))) {
			matchDonors((UUID) row[0], (BloodGroup) row[1], (District) row[2]);
		}
	}

	/** The latest donation a hospital recorded for this donor profile, if any. */
	@Transactional(readOnly = true)
	public Optional<LocalDate> latestRecordedDonation(UUID donorProfileId) {
		return matches.latestDonation(donorProfileId);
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
