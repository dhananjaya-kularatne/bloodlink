package com.bloodlink.hospital;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Hospital management for the platform admin. */
@RestController
@RequestMapping("/api/v1/hospitals")
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
class HospitalController {

	private final HospitalService hospitalService;

	HospitalController(HospitalService hospitalService) {
		this.hospitalService = hospitalService;
	}

	@GetMapping
	List<HospitalResponse> list() {
		return hospitalService.list().stream().map(HospitalResponse::of).toList();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	HospitalResponse create(@Valid @RequestBody HospitalRequest request) {
		return HospitalResponse.of(hospitalService.create(request));
	}

	@PostMapping("/{id}/activate")
	HospitalResponse activate(@PathVariable UUID id) {
		return HospitalResponse.of(hospitalService.setActive(id, true));
	}

	@PostMapping("/{id}/deactivate")
	HospitalResponse deactivate(@PathVariable UUID id) {
		return HospitalResponse.of(hospitalService.setActive(id, false));
	}

	@GetMapping("/{id}/members")
	List<MemberResponse> members(@PathVariable UUID id) {
		return hospitalService.members(id).stream().map(MemberResponse::of).toList();
	}

	@PostMapping("/{id}/members")
	@ResponseStatus(HttpStatus.CREATED)
	MemberResponse addMember(@PathVariable UUID id, @Valid @RequestBody MemberRequest request) {
		return MemberResponse.of(hospitalService.addMember(id, request.email(), request.hospitalRole()));
	}

	@DeleteMapping("/{id}/members/{userId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void removeMember(@PathVariable UUID id, @PathVariable UUID userId) {
		hospitalService.removeMember(id, userId);
	}

}
