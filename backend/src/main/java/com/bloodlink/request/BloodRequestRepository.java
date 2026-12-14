package com.bloodlink.request;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface BloodRequestRepository extends JpaRepository<BloodRequest, UUID> {

	List<BloodRequest> findByHospitalIdOrderByCreatedAtDesc(UUID hospitalId);

	// Looking up by both IDs keeps one hospital from reading another's request.
	Optional<BloodRequest> findByIdAndHospitalId(UUID id, UUID hospitalId);

}
