package com.bloodlink.hospital;

import java.util.UUID;

import com.bloodlink.user.AppUser;

/** An account linked to a hospital, as the platform admin sees it. */
record MemberResponse(UUID id, String email, String givenName, String familyName) {

	static MemberResponse of(AppUser user) {
		return new MemberResponse(user.getId(), user.getEmail(), user.getGivenName(), user.getFamilyName());
	}

}
