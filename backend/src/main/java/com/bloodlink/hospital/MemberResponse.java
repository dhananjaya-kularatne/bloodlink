package com.bloodlink.hospital;

import java.util.UUID;

import com.bloodlink.user.AppUser;

/** An account linked to a hospital. role is hospital_admin, hospital_staff, or null if they no longer have one. */
record MemberResponse(UUID id, String username, String email, String givenName, String familyName, String role) {

	static MemberResponse of(AppUser user) {
		String role = user.getHospitalRole() == null ? null : user.getHospitalRole().claimValue();
		return new MemberResponse(user.getId(), user.getUsername(), user.getEmail(), user.getGivenName(),
				user.getFamilyName(), role);
	}

}
