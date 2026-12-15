package com.bloodlink.request;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.bloodlink.common.BloodGroup;

/** A request as its own hospital sees it, with how many donors were matched but not who they are. */
record BloodRequestResponse(UUID id, BloodGroup bloodGroup, int unitsNeeded, Urgency urgency, LocalDate neededBy,
		String notes, RequestStatus status, Instant createdAt, int matchedDonors) {

	static BloodRequestResponse of(BloodRequest request, int matchedDonors) {
		return new BloodRequestResponse(request.getId(), request.getBloodGroup(), request.getUnitsNeeded(),
				request.getUrgency(), request.getNeededBy(), request.getNotes(), request.getStatus(),
				request.getCreatedAt(), matchedDonors);
	}

}
