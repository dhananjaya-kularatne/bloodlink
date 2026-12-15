package com.bloodlink.user;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.bloodlink.auth.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A person who has signed in to BloodLink, linked to their Choreo IAM identity. */
@Entity
@Table(name = "app_user")
public class AppUser {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	// The token's sub claim: the user's permanent ID in Choreo IAM.
	@Column(nullable = false, unique = true, updatable = false)
	private String iamSubject;

	private String email;

	private String givenName;

	private String familyName;

	// HOSPITAL_ADMIN or HOSPITAL_STAFF from the latest token; null for everyone else.
	@Enumerated(EnumType.STRING)
	private Role hospitalRole;

	// Set by the platform admin for hospital admins and staff; null for everyone else.
	private UUID hospitalId;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@Column(nullable = false)
	private Instant updatedAt;

	protected AppUser() {
	}

	AppUser(String iamSubject, IamProfile profile, Instant now) {
		this.iamSubject = iamSubject;
		this.email = profile.email();
		this.givenName = profile.givenName();
		this.familyName = profile.familyName();
		this.hospitalRole = profile.hospitalRole();
		this.createdAt = now;
		this.updatedAt = now;
	}

	// Keeps name, email and hospital role in step with Choreo IAM, touching the row only when they change.
	void updateProfile(IamProfile profile, Instant now) {
		if (Objects.equals(email, profile.email())
				&& Objects.equals(givenName, profile.givenName())
				&& Objects.equals(familyName, profile.familyName())
				&& hospitalRole == profile.hospitalRole()) {
			return;
		}
		this.email = profile.email();
		this.givenName = profile.givenName();
		this.familyName = profile.familyName();
		this.hospitalRole = profile.hospitalRole();
		this.updatedAt = now;
	}

	void assignHospital(UUID hospitalId, Instant now) {
		if (!Objects.equals(this.hospitalId, hospitalId)) {
			this.hospitalId = hospitalId;
			this.updatedAt = now;
		}
	}

	public UUID getId() {
		return id;
	}

	public String getIamSubject() {
		return iamSubject;
	}

	public String getEmail() {
		return email;
	}

	public String getGivenName() {
		return givenName;
	}

	public String getFamilyName() {
		return familyName;
	}

	public Role getHospitalRole() {
		return hospitalRole;
	}

	public UUID getHospitalId() {
		return hospitalId;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

}
