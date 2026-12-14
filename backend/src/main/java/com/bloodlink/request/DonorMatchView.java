package com.bloodlink.request;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.bloodlink.common.BloodGroup;
import com.bloodlink.matching.MatchStatus;

/**
 * A matched donor as their hospital sees them. Until the donor accepts, only the status is shared; the name and
 * phone number exist only in {@link Revealed}, which is used after acceptance.
 */
sealed interface DonorMatchView {

	UUID id();

	/** Before acceptance (pending or declined): no name, no phone. */
	record Hidden(UUID id, MatchStatus status, Instant respondedAt) implements DonorMatchView {
	}

	/** After the donor accepted: who they are and how to reach them. */
	record Revealed(UUID id, MatchStatus status, Instant respondedAt, LocalDate donatedOn, String name, String phone,
			BloodGroup bloodGroup) implements DonorMatchView {
	}

}
