package com.bloodlink.request;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.bloodlink.common.BloodGroup;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A hospital's request for blood of one group. */
@Entity
@Table(name = "blood_request")
public class BloodRequest {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(nullable = false, updatable = false)
	private UUID hospitalId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, updatable = false)
	private BloodGroup bloodGroup;

	@Column(nullable = false)
	private int unitsNeeded;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private Urgency urgency;

	@Column(nullable = false)
	private LocalDate neededBy;

	private String notes;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private RequestStatus status;

	@Column(nullable = false, updatable = false)
	private UUID createdBy;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@Column(nullable = false)
	private Instant updatedAt;

	protected BloodRequest() {
	}

	BloodRequest(UUID hospitalId, UUID createdBy, NewBloodRequest request, Instant now) {
		this.hospitalId = hospitalId;
		this.createdBy = createdBy;
		this.bloodGroup = request.bloodGroup();
		this.unitsNeeded = request.unitsNeeded();
		this.urgency = request.urgency();
		this.neededBy = request.neededBy();
		this.notes = request.notes() == null || request.notes().isBlank() ? null : request.notes().strip();
		this.status = RequestStatus.OPEN;
		this.createdAt = now;
		this.updatedAt = now;
	}

	void fulfil(Instant now) {
		this.status = RequestStatus.FULFILLED;
		this.updatedAt = now;
	}

	void cancel(Instant now) {
		this.status = RequestStatus.CANCELLED;
		this.updatedAt = now;
	}

	public boolean isOpen() {
		return status == RequestStatus.OPEN;
	}

	public UUID getId() {
		return id;
	}

	public UUID getHospitalId() {
		return hospitalId;
	}

	public BloodGroup getBloodGroup() {
		return bloodGroup;
	}

	public int getUnitsNeeded() {
		return unitsNeeded;
	}

	public Urgency getUrgency() {
		return urgency;
	}

	public LocalDate getNeededBy() {
		return neededBy;
	}

	public String getNotes() {
		return notes;
	}

	public RequestStatus getStatus() {
		return status;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

}
