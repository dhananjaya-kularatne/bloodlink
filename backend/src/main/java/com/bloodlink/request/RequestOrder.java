package com.bloodlink.request;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;

import com.bloodlink.matching.MatchStatus;

/** The order requests are listed in: what needs action first, then the most pressing. */
final class RequestOrder {

	/** A hospital's requests: open ones first, urgent before normal, then the earliest needed-by date. */
	static final Comparator<BloodRequest> HOSPITAL = Comparator
			.comparingInt((BloodRequest r) -> r.getStatus() == RequestStatus.OPEN ? 0 : 1)
			.thenComparing((a, b) -> a.getStatus() == RequestStatus.OPEN
					? pressing(a.getUrgency(), a.getNeededBy(), b.getUrgency(), b.getNeededBy())
					: 0)
			.thenComparing(BloodRequest::getCreatedAt, Comparator.reverseOrder());

	/** A donor's requests: open ones awaiting their answer, then other open ones, then closed ones. */
	static final Comparator<MatchedRequestResponse> DONOR = Comparator
			.comparingInt(RequestOrder::donorGroup)
			.thenComparing((a, b) -> donorGroup(a) < 2
					? pressing(a.urgency(), a.neededBy(), b.urgency(), b.neededBy())
					: 0)
			.thenComparing(MatchedRequestResponse::matchedAt, Comparator.<Instant>reverseOrder());

	private RequestOrder() {
	}

	private static int donorGroup(MatchedRequestResponse match) {
		if (match.requestStatus() != RequestStatus.OPEN) {
			return 2;
		}
		return match.status() == MatchStatus.PENDING ? 0 : 1;
	}

	// Urgent before normal, then the earliest needed-by date.
	private static int pressing(Urgency urgencyA, LocalDate neededByA, Urgency urgencyB, LocalDate neededByB) {
		int byUrgency = Boolean.compare(urgencyA != Urgency.URGENT, urgencyB != Urgency.URGENT);
		return byUrgency != 0 ? byUrgency : neededByA.compareTo(neededByB);
	}

}
