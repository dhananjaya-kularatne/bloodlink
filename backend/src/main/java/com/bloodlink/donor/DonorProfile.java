package com.bloodlink.donor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.bloodlink.common.BloodGroup;
import com.bloodlink.common.District;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A donor's details used for matching. Only the donor can see or change them. */
@Entity
@Table(name = "donor_profile")
public class DonorProfile {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(nullable = false, unique = true, updatable = false)
	private UUID userId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private BloodGroup bloodGroup;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private District district;

	@Column(nullable = false)
	private String phone;

	// Shown to hospitals only when the account has no name in Choreo IAM.
	private String fullName;

	@Column(nullable = false)
	private LocalDate dateOfBirth;

	private LocalDate lastDonationDate;

	@Column(nullable = false)
	private boolean available;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@Column(nullable = false)
	private Instant updatedAt;

	protected DonorProfile() {
	}

	DonorProfile(UUID userId, Instant now) {
		this.userId = userId;
		this.createdAt = now;
	}

	void update(DonorProfileRequest request, String phone, Instant now) {
		this.bloodGroup = request.bloodGroup();
		this.district = request.district();
		this.phone = phone;
		this.fullName = request.fullName() == null || request.fullName().isBlank() ? null : request.fullName().strip();
		this.dateOfBirth = request.dateOfBirth();
		this.lastDonationDate = request.lastDonationDate();
		this.available = request.available();
		this.updatedAt = now;
	}

	void setAvailable(boolean available, Instant now) {
		if (this.available != available) {
			this.available = available;
			this.updatedAt = now;
		}
	}

	// Never moves the date back, so an older donation confirmed late can't shorten the wait.
	void recordDonation(LocalDate day, Instant now) {
		if (lastDonationDate == null || day.isAfter(lastDonationDate)) {
			this.lastDonationDate = day;
			this.updatedAt = now;
		}
	}

	public UUID getId() {
		return id;
	}

	public UUID getUserId() {
		return userId;
	}

	public BloodGroup getBloodGroup() {
		return bloodGroup;
	}

	public District getDistrict() {
		return district;
	}

	public String getPhone() {
		return phone;
	}

	public String getFullName() {
		return fullName;
	}

	public LocalDate getDateOfBirth() {
		return dateOfBirth;
	}

	public LocalDate getLastDonationDate() {
		return lastDonationDate;
	}

	public boolean isAvailable() {
		return available;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

}
