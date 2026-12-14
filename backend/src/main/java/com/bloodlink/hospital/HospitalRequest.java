package com.bloodlink.hospital;

import com.bloodlink.common.District;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The details sent when adding or editing a hospital. */
record HospitalRequest(@NotBlank @Size(max = 200) String name, @NotNull District district) {
}
