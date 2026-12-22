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

	// Null until a token or Choreo IAM tells us.
	private String username;

	private String email;

	@Column(nullable = false)
	private boolean emailVerified;

	private String givenName;

	private String familyName;

	// HOSPITAL_ADMIN or HOSPITAL_STAFF; null for everyone else.
	@Enumerated(EnumType.STRING)
	private Role hospitalRole;

	// When BloodLink last gave or took a hospital role; tokens issued before it are out of date.
	private Instant roleAssignedAt;

	@Column(nullable = false)
	private boolean platformAdmin;

	// The hospital an admin or staff member works for; null for everyone else.
	private UUID hospitalId;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@Column(nullable = false)
	private Instant updatedAt;

	protected AppUser() {
	}

	AppUser(String iamSubject, IamProfile profile, Instant now) {
		this.iamSubject = iamSubject;
		this.username = profile.username();
		this.email = profile.email();
		this.emailVerified = profile.emailVerified();
		this.givenName = profile.givenName();
		this.familyName = profile.familyName();
		this.hospitalRole = profile.hospitalRole();
		this.platformAdmin = profile.platformAdmin();
		this.createdAt = now;
		this.updatedAt = now;
	}

	// Keeps the profile in step with Choreo IAM, touching the row only when something changes.
	void updateProfile(IamProfile profile, Instant now) {
		Role tokenRole = issuedBeforeRoleChange(profile) ? hospitalRole : profile.hospitalRole();
		// Tokens may not carry the username, so a missing one keeps what we have.
		String tokenUsername = profile.username() == null ? username : profile.username();
		if (Objects.equals(username, tokenUsername)
				&& Objects.equals(email, profile.email())
				&& emailVerified == profile.emailVerified()
				&& Objects.equals(givenName, profile.givenName())
				&& Objects.equals(familyName, profile.familyName())
				&& hospitalRole == tokenRole
				&& platformAdmin == profile.platformAdmin()) {
			return;
		}
		this.username = tokenUsername;
		this.email = profile.email();
		this.emailVerified = profile.emailVerified();
		this.givenName = profile.givenName();
		this.familyName = profile.familyName();
		this.hospitalRole = tokenRole;
		this.platformAdmin = profile.platformAdmin();
		this.updatedAt = now;
	}

	// A token without an issue time counts as old, so it can't undo a role given in BloodLink.
	private boolean issuedBeforeRoleChange(IamProfile profile) {
		return roleAssignedAt != null && (profile.issuedAt() == null || profile.issuedAt().isBefore(roleAssignedAt));
	}

	void setUsername(String username, Instant now) {
		this.username = username;
		this.updatedAt = now;
	}

	void joinHospital(UUID hospitalId, Role role, Instant now) {
		this.hospitalId = hospitalId;
		this.hospitalRole = role;
		this.roleAssignedAt = now;
		this.updatedAt = now;
	}

	void leaveHospital(Instant now) {
		joinHospital(null, null, now);
	}

	public UUID getId() {
		return id;
	}

	public String getIamSubject() {
		return iamSubject;
	}

	public String getUsername() {
		return username;
	}

	public String getEmail() {
		return email;
	}

	public boolean isEmailVerified() {
		return emailVerified;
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

	public boolean isPlatformAdmin() {
		return platformAdmin;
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
