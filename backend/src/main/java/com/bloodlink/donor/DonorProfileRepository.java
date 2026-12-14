package com.bloodlink.donor;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface DonorProfileRepository extends JpaRepository<DonorProfile, UUID> {

	Optional<DonorProfile> findByUserId(UUID userId);

}
