package com.bloodlink.donor;

import java.time.Instant;
import java.time.LocalDate;

import com.bloodlink.common.BloodGroup;
import com.bloodlink.common.District;

/** A donor's own profile, returned only to that donor. */
record DonorProfileResponse(BloodGroup bloodGroup, District district, String phone, LocalDate dateOfBirth,
		LocalDate lastDonationDate, boolean available, String fullName, Instant updatedAt) {

	static DonorProfileResponse of(DonorProfile profile) {
		return new DonorProfileResponse(profile.getBloodGroup(), profile.getDistrict(), profile.getPhone(),
				profile.getDateOfBirth(), profile.getLastDonationDate(), profile.isAvailable(), profile.getFullName(),
				profile.getUpdatedAt());
	}

}
