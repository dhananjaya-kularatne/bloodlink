package com.bloodlink.matching;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.bloodlink.common.BloodGroup;
import com.bloodlink.common.District;
import com.bloodlink.donor.DonorProfile;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/**
 * Finds donor profiles that pass every matching rule; the dates are worked out by DonorMatcher.
 * People with a hospital role are skipped: as staff they can't see or answer matches.
 */
interface EligibleDonorRepository extends Repository<DonorProfile, UUID> {

	@Query("""
			select p.id from DonorProfile p
			where p.bloodGroup in :groups
			  and p.district = :district
			  and p.available = true
			  and (p.lastDonationDate is null or p.lastDonationDate <= :lastDonatedOnOrBefore)
			  and p.dateOfBirth <= :bornOnOrBefore
			  and p.dateOfBirth > :bornAfter
			  and not exists (select u from AppUser u where u.id = p.userId and u.hospitalRole is not null)
			  and not exists (select m from RequestMatch m where m.requestId = :requestId and m.donorId = p.id)
			""")
	List<UUID> findEligible(UUID requestId, Collection<BloodGroup> groups, District district,
			LocalDate lastDonatedOnOrBefore, LocalDate bornOnOrBefore, LocalDate bornAfter);

	/** The same rules for one donor; empty if they don't pass (the district is checked per request). */
	@Query("""
			select p from DonorProfile p
			where p.id = :id
			  and p.available = true
			  and (p.lastDonationDate is null or p.lastDonationDate <= :lastDonatedOnOrBefore)
			  and p.dateOfBirth <= :bornOnOrBefore
			  and p.dateOfBirth > :bornAfter
			  and not exists (select u from AppUser u where u.id = p.userId and u.hospitalRole is not null)
			""")
	Optional<DonorProfile> findIfEligible(UUID id, LocalDate lastDonatedOnOrBefore, LocalDate bornOnOrBefore,
			LocalDate bornAfter);

	/** Open, not yet overdue requests of active hospitals in the district that this donor isn't matched to. */
	@Query("""
			select r.id from BloodRequest r
			join Hospital h on h.id = r.hospitalId
			where r.status = com.bloodlink.request.RequestStatus.OPEN
			  and r.neededBy >= :today
			  and h.active = true
			  and h.district = :district
			  and r.bloodGroup in :patientGroups
			  and not exists (select m from RequestMatch m where m.requestId = r.id and m.donorId = :donorId)
			""")
	List<UUID> findOpenRequestsFor(UUID donorId, District district, Collection<BloodGroup> patientGroups,
			LocalDate today);

	/** Rows of [request ID, blood group, district] for a hospital's open, not yet overdue requests. */
	@Query("""
			select r.id, r.bloodGroup, h.district from BloodRequest r
			join Hospital h on h.id = r.hospitalId
			where r.hospitalId = :hospitalId
			  and r.status = com.bloodlink.request.RequestStatus.OPEN
			  and r.neededBy >= :today
			""")
	List<Object[]> findOpenRequestsOf(UUID hospitalId, LocalDate today);

}
