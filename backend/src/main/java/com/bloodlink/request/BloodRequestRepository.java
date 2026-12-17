package com.bloodlink.request;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface BloodRequestRepository extends JpaRepository<BloodRequest, UUID> {

	List<BloodRequest> findByHospitalIdOrderByCreatedAtDesc(UUID hospitalId);

	// Looking up by both IDs keeps one hospital from reading another's request.
	Optional<BloodRequest> findByIdAndHospitalId(UUID id, UUID hospitalId);

	/** The requests a donor was matched to, found from their own user ID. The service puts them in order. */
	@Query("""
			select new com.bloodlink.request.MatchedRequestResponse(
			    m.id, h.name, h.district, r.bloodGroup, r.urgency, r.neededBy, m.status, m.createdAt, r.status)
			from RequestMatch m
			join DonorProfile p on p.id = m.donorId
			join BloodRequest r on r.id = m.requestId
			join Hospital h on h.id = r.hospitalId
			where p.userId = :userId
			order by m.createdAt desc
			""")
	List<MatchedRequestResponse> findMatchesOfDonor(UUID userId);

	/** The donations hospitals confirmed for this donor, newest first. */
	@Query("""
			select new com.bloodlink.request.DonationResponse(m.id, h.name, h.district, m.donatedOn)
			from RequestMatch m
			join DonorProfile p on p.id = m.donorId
			join BloodRequest r on r.id = m.requestId
			join Hospital h on h.id = r.hospitalId
			where p.userId = :userId and m.status = com.bloodlink.matching.MatchStatus.DONATED
			order by m.donatedOn desc, m.id
			""")
	List<DonationResponse> findDonationsOf(UUID userId);

	/** The donors matched to one request, with contact details that only accepted matches may show. */
	@Query("""
			select new com.bloodlink.request.MatchContactRow(
			    m.id, m.status, m.respondedAt, m.donatedOn, u.givenName, u.familyName, p.fullName, p.phone, p.bloodGroup)
			from RequestMatch m
			join DonorProfile p on p.id = m.donorId
			join AppUser u on u.id = p.userId
			where m.requestId = :requestId
			order by m.createdAt, m.id
			""")
	List<MatchContactRow> findMatchContacts(UUID requestId);

	/** Marks open requests whose needed-by date is before today as expired. Returns how many changed. */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("""
			update BloodRequest r set r.status = :expired, r.updatedAt = :now
			where r.status = :open and r.neededBy < :today
			""")
	int expireOverdue(LocalDate today, Instant now, RequestStatus open, RequestStatus expired);

}
