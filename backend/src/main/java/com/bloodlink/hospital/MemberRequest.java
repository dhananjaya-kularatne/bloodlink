package com.bloodlink.hospital;

import com.bloodlink.auth.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** The email of an account to add to a hospital, and the role to give it. */
record MemberRequest(
		@NotBlank @Email @Size(max = 320) String email,
		@NotNull @Pattern(regexp = "hospital_admin|hospital_staff") String role) {

	Role hospitalRole() {
		return "hospital_admin".equals(role) ? Role.HOSPITAL_ADMIN : Role.HOSPITAL_STAFF;
	}

}
