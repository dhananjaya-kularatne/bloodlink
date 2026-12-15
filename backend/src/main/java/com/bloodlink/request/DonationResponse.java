package com.bloodlink.request;

import java.time.LocalDate;
import java.util.UUID;

import com.bloodlink.common.District;

/** One donation a hospital confirmed, as the donor sees it in their history. The ID is the match's. */
public record DonationResponse(UUID id, String hospitalName, District district, LocalDate donatedOn) {
}
