package com.bloodlink.donor;

import jakarta.validation.constraints.NotNull;

record AvailabilityRequest(@NotNull Boolean available) {
}
