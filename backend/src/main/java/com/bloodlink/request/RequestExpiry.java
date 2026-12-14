package com.bloodlink.request;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Expires open requests once their needed-by date has passed. It runs before requests are read or changed, so
 * nobody sees or answers an overdue request as open, and no scheduled job is needed.
 */
@Component
class RequestExpiry {

	private final BloodRequestRepository requests;

	private final Clock clock;

	RequestExpiry(BloodRequestRepository requests, Clock clock) {
		this.requests = requests;
		this.clock = clock;
	}

	@Transactional
	void expireOverdue() {
		requests.expireOverdue(LocalDate.now(clock), Instant.now(clock).truncatedTo(ChronoUnit.MICROS),
				RequestStatus.OPEN, RequestStatus.EXPIRED);
	}

}
