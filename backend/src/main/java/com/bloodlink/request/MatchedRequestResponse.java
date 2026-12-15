package com.bloodlink.request;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.bloodlink.common.BloodGroup;
import com.bloodlink.common.District;
import com.bloodlink.matching.MatchStatus;

/**
 * A request as a matched donor sees it: only what they need to decide. Notes, units and other donors stay with the
 * hospital. The ID is the match's, not the request's; status is the donor's answer, requestStatus the request's.
 */
public record MatchedRequestResponse(UUID id, String hospitalName, District district, BloodGroup bloodGroup,
		Urgency urgency, LocalDate neededBy, MatchStatus status, Instant matchedAt, RequestStatus requestStatus) {
}
