package com.bloodlink.request;

import java.util.List;

import com.bloodlink.user.UserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The signed-in donor's confirmed donations. */
@RestController
@RequestMapping("/api/v1/donors/me/donations")
@PreAuthorize("hasRole('DONOR')")
class DonationHistoryController {

	private final BloodRequestService requestService;

	private final UserService userService;

	DonationHistoryController(BloodRequestService requestService, UserService userService) {
		this.requestService = requestService;
		this.userService = userService;
	}

	@GetMapping
	List<DonationResponse> list(@AuthenticationPrincipal Jwt jwt) {
		return requestService.donationsOf(userService.syncFromToken(jwt));
	}

}
