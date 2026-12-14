package com.bloodlink.hospital;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The email of an account to link to a hospital. */
record MemberRequest(@NotBlank @Email @Size(max = 320) String email) {
}
