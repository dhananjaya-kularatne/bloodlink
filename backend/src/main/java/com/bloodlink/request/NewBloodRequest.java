package com.bloodlink.request;

import java.time.LocalDate;

import com.bloodlink.common.BloodGroup;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** What hospital staff fill in to post a request. */
record NewBloodRequest(
		@NotNull BloodGroup bloodGroup,
		@NotNull @Min(value = 1, message = "Ask for at least 1 unit")
		@Max(value = 20, message = "Ask for at most 20 units") Integer unitsNeeded,
		@NotNull Urgency urgency,
		@NotNull LocalDate neededBy,
		@Size(max = 500) String notes) {
}
