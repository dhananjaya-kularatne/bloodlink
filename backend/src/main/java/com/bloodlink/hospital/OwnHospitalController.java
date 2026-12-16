package com.bloodlink.hospital;

import java.util.List;
import java.util.UUID;

import com.bloodlink.user.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** A hospital user's own hospital, found from their account rather than from the URL. */
@RestController
@RequestMapping("/api/v1/hospitals/mine")
class OwnHospitalController {

	private final HospitalService hospitalService;

	private final UserService userService;

	OwnHospitalController(HospitalService hospitalService, UserService userService) {
		this.hospitalService = hospitalService;
		this.userService = userService;
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('HOSPITAL_ADMIN', 'HOSPITAL_STAFF')")
	HospitalResponse get(@AuthenticationPrincipal Jwt jwt) {
		return HospitalResponse.of(hospitalService.hospitalOf(userService.syncFromToken(jwt)));
	}

	@PutMapping
	@PreAuthorize("hasRole('HOSPITAL_ADMIN')")
	HospitalResponse update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody HospitalRequest request) {
		return HospitalResponse.of(hospitalService.updateOwn(userService.syncFromToken(jwt), request));
	}

	@GetMapping("/members")
	@PreAuthorize("hasRole('HOSPITAL_ADMIN')")
	List<MemberResponse> members(@AuthenticationPrincipal Jwt jwt) {
		return hospitalService.ownMembers(userService.syncFromToken(jwt)).stream().map(MemberResponse::of).toList();
	}

	@PostMapping("/members")
	@PreAuthorize("hasRole('HOSPITAL_ADMIN')")
	@ResponseStatus(HttpStatus.CREATED)
	MemberResponse addMember(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody MemberRequest request) {
		return MemberResponse.of(hospitalService.addOwnMember(userService.syncFromToken(jwt), request.email(),
				request.hospitalRole()));
	}

	@DeleteMapping("/members/{userId}")
	@PreAuthorize("hasRole('HOSPITAL_ADMIN')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void removeMember(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID userId) {
		hospitalService.removeOwnMember(userService.syncFromToken(jwt), userId);
	}

}
