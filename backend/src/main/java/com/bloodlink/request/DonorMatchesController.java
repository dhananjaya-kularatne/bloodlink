package com.bloodlink.request;

import java.util.List;
import java.util.UUID;

import com.bloodlink.user.UserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The requests the signed-in donor was matched to. The donor comes from the token, never from the URL. */
@RestController
@RequestMapping("/api/v1/donors/me/matches")
@PreAuthorize("hasRole('DONOR')")
class DonorMatchesController {

	private final BloodRequestService requestService;

	private final DonorResponseService responseService;

	private final UserService userService;

	DonorMatchesController(BloodRequestService requestService, DonorResponseService responseService,
			UserService userService) {
		this.requestService = requestService;
		this.responseService = responseService;
		this.userService = userService;
	}

	@GetMapping
	List<MatchedRequestResponse> list(@AuthenticationPrincipal Jwt jwt) {
		return requestService.matchesOf(userService.syncFromToken(jwt));
	}

	@PostMapping("/{matchId}/accept")
	MatchedRequestResponse accept(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID matchId) {
		return responseService.respond(userService.syncFromToken(jwt), matchId, true);
	}

	@PostMapping("/{matchId}/decline")
	MatchedRequestResponse decline(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID matchId) {
		return responseService.respond(userService.syncFromToken(jwt), matchId, false);
	}

}
