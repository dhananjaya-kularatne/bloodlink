package com.bloodlink.request;

import java.util.List;

import com.bloodlink.user.UserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** The requests the signed-in donor was matched to. The donor comes from the token, never from the URL. */
@RestController
@PreAuthorize("hasRole('DONOR')")
class DonorMatchesController {

	private final BloodRequestService requestService;

	private final UserService userService;

	DonorMatchesController(BloodRequestService requestService, UserService userService) {
		this.requestService = requestService;
		this.userService = userService;
	}

	@GetMapping("/api/v1/donors/me/matches")
	List<MatchedRequestResponse> list(@AuthenticationPrincipal Jwt jwt) {
		return requestService.matchesOf(userService.syncFromToken(jwt));
	}

}
