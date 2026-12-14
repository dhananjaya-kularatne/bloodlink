package com.bloodlink.request;

import java.time.Instant;
import java.util.UUID;

import com.bloodlink.common.BloodGroup;
import com.bloodlink.matching.MatchStatus;

/** One matched donor with contact details, as loaded for a hospital. Never returned as is: see DonorMatchView. */
public record MatchContactRow(UUID id, MatchStatus status, Instant respondedAt, String givenName, String familyName,
		String email, String phone, BloodGroup bloodGroup) {

	// Contact details are shared from the moment the donor accepts, and stay shared after they donate.
	DonorMatchView toView() {
		if (status != MatchStatus.ACCEPTED && status != MatchStatus.DONATED) {
			return new DonorMatchView.Hidden(id, status, respondedAt);
		}
		String name = String.join(" ", givenName == null ? "" : givenName, familyName == null ? "" : familyName)
				.strip();
		return new DonorMatchView.Revealed(id, status, respondedAt, name.isEmpty() ? email : name, phone, bloodGroup);
	}

}
