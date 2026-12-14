package com.bloodlink.request;

import java.util.List;
import java.util.UUID;

import com.bloodlink.user.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Blood requests of the signed-in user's own hospital. */
@RestController
@RequestMapping("/api/v1/requests")
@PreAuthorize("hasAnyRole('HOSPITAL_ADMIN', 'HOSPITAL_STAFF')")
class BloodRequestController {

	private final BloodRequestService requestService;

	private final UserService userService;

	private final RequestOutcomeService outcomes;

	BloodRequestController(BloodRequestService requestService, UserService userService,
			RequestOutcomeService outcomes) {
		this.requestService = requestService;
		this.userService = userService;
		this.outcomes = outcomes;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	BloodRequestResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody NewBloodRequest form) {
		return requestService.create(userService.syncFromToken(jwt), form);
	}

	@GetMapping
	List<BloodRequestResponse> list(@AuthenticationPrincipal Jwt jwt) {
		return requestService.listOwn(userService.syncFromToken(jwt));
	}

	@GetMapping("/{id}")
	BloodRequestResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
		return requestService.getOwn(userService.syncFromToken(jwt), id);
	}

	@GetMapping("/{id}/matches")
	List<DonorMatchView> matches(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
		return requestService.matchedDonors(userService.syncFromToken(jwt), id);
	}

	@PostMapping("/{id}/matches/{matchId}/donated")
	DonorMatchView markDonated(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @PathVariable UUID matchId) {
		return outcomes.markDonated(userService.syncFromToken(jwt), id, matchId);
	}

	@PostMapping("/{id}/fulfil")
	BloodRequestResponse fulfil(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
		return outcomes.fulfil(userService.syncFromToken(jwt), id);
	}

	// Cancelling throws away the matches, so only the hospital admin may do it.
	@PostMapping("/{id}/cancel")
	@PreAuthorize("hasRole('HOSPITAL_ADMIN')")
	BloodRequestResponse cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
		return outcomes.cancel(userService.syncFromToken(jwt), id);
	}

}
