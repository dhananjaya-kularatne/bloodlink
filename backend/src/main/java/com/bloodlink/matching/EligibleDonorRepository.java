package com.bloodlink.matching;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import com.bloodlink.common.BloodGroup;
import com.bloodlink.common.District;
import com.bloodlink.donor.DonorProfile;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Finds donor profiles that pass every matching rule; the dates are worked out by DonorMatcher. */
interface EligibleDonorRepository extends Repository<DonorProfile, UUID> {

	@Query("""
			select p.id from DonorProfile p
			where p.bloodGroup in :groups
			  and p.district = :district
			  and p.available = true
			  and (p.lastDonationDate is null or p.lastDonationDate <= :lastDonatedOnOrBefore)
			  and p.dateOfBirth <= :bornOnOrBefore
			  and p.dateOfBirth > :bornAfter
			""")
	List<UUID> findEligible(Collection<BloodGroup> groups, District district, LocalDate lastDonatedOnOrBefore,
			LocalDate bornOnOrBefore, LocalDate bornAfter);

}
