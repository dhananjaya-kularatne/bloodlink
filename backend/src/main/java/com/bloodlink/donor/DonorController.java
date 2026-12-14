package com.bloodlink.donor;

import com.bloodlink.user.UserService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The signed-in donor's own profile. There is no way to ask for another donor's. */
@RestController
@RequestMapping("/api/v1/donors/me")
@PreAuthorize("hasRole('DONOR')")
class DonorController {

	private final DonorService donorService;

	private final UserService userService;

	DonorController(DonorService donorService, UserService userService) {
		this.donorService = donorService;
		this.userService = userService;
	}

	@GetMapping
	DonorProfileResponse get(@AuthenticationPrincipal Jwt jwt) {
		return DonorProfileResponse.of(donorService.profileOf(userService.syncFromToken(jwt)));
	}

	@PutMapping
	DonorProfileResponse save(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DonorProfileRequest request) {
		return DonorProfileResponse.of(donorService.save(userService.syncFromToken(jwt), request));
	}

	@PutMapping("/availability")
	DonorProfileResponse setAvailability(@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody AvailabilityRequest request) {
		return DonorProfileResponse.of(donorService.setAvailable(userService.syncFromToken(jwt), request.available()));
	}

}
