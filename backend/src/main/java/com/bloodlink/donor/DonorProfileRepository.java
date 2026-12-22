package com.bloodlink.donor;

import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

interface DonorProfileRepository extends JpaRepository<DonorProfile, UUID> {

	Optional<DonorProfile> findByUserId(UUID userId);

	// Locks the row until the transaction ends, so a donor's edit and a hospital's recorded donation take turns.
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select p from DonorProfile p where p.userId = :userId")
	Optional<DonorProfile> lockByUserId(UUID userId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select p from DonorProfile p where p.id = :id")
	Optional<DonorProfile> lockById(UUID id);

}
