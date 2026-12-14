package com.bloodlink.matching;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** One donor matched to one blood request. */
@Entity
@Table(name = "request_match")
public class RequestMatch {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(nullable = false, updatable = false)
	private UUID requestId;

	// The donor's donor_profile ID.
	@Column(nullable = false, updatable = false)
	private UUID donorId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private MatchStatus status;

	private Instant respondedAt;

	private LocalDate donatedOn;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	protected RequestMatch() {
	}

	RequestMatch(UUID requestId, UUID donorId, Instant now) {
		this.requestId = requestId;
		this.donorId = donorId;
		this.status = MatchStatus.PENDING;
		this.createdAt = now;
	}

	/** Records the donor's answer to a pending match. */
	public void respond(boolean accept, Instant now) {
		this.status = accept ? MatchStatus.ACCEPTED : MatchStatus.DECLINED;
		this.respondedAt = now;
	}

	/** Records that the hospital saw this donor give blood on the given day. */
	public void markDonated(LocalDate day) {
		this.status = MatchStatus.DONATED;
		this.donatedOn = day;
	}

	public UUID getId() {
		return id;
	}

	public UUID getRequestId() {
		return requestId;
	}

	public UUID getDonorId() {
		return donorId;
	}

	public MatchStatus getStatus() {
		return status;
	}

	public Instant getRespondedAt() {
		return respondedAt;
	}

	public LocalDate getDonatedOn() {
		return donatedOn;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

}
