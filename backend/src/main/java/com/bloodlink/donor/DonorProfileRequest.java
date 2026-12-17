package com.bloodlink.donor;

import java.time.LocalDate;

import com.bloodlink.common.BloodGroup;
import com.bloodlink.common.District;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** What a donor fills in on their profile form. */
record DonorProfileRequest(
		@NotNull BloodGroup bloodGroup,
		@NotNull District district,
		@NotBlank @Pattern(regexp = "(\\+94|0)7\\d{8}", message = "Enter a Sri Lankan mobile number, such as 0771234567")
		String phone,
		@NotNull @Past LocalDate dateOfBirth,
		@PastOrPresent LocalDate lastDonationDate,
		@NotNull Boolean available,
		@Size(max = 255) String fullName) {
}
