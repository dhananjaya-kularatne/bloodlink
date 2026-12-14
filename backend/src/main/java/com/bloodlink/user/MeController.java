package com.bloodlink.user;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
class MeController {

	private final UserService userService;

	MeController(UserService userService) {
		this.userService = userService;
	}

	/** Who is signed in. The frontend calls this after sign-in, which also saves new users. */
	@GetMapping("/me")
	MeResponse me(@AuthenticationPrincipal Jwt jwt, Authentication authentication) {
		AppUser user = userService.syncFromToken(jwt);
		return MeResponse.of(user, authentication.getAuthorities());
	}

}
