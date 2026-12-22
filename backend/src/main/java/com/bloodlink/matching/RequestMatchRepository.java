package com.bloodlink.matching;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.bloodlink.common.BloodGroup;
import com.bloodlink.common.District;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface RequestMatchRepository extends JpaRepository<RequestMatch, UUID> {

	/** Rows of [request ID, number of matched donors], one per request that has matches. */
	@Query("""
			select m.requestId, count(m) from RequestMatch m
			where m.requestId in :requestIds
			group by m.requestId
			""")
	List<Object[]> countByRequestIds(Collection<UUID> requestIds);

	/** A match that belongs to this donor, found from their own user ID; empty for anyone else's match. */
	@Query("""
			select m from RequestMatch m
			join DonorProfile p on p.id = m.donorId
			where m.id = :matchId and p.userId = :userId
			""")
	Optional<RequestMatch> findOwnMatch(UUID matchId, UUID userId);

	Optional<RequestMatch> findByIdAndRequestId(UUID id, UUID requestId);

	/** The latest donation a hospital recorded for this donor, if any. */
	@Query("select max(m.donatedOn) from RequestMatch m where m.donorId = :donorId")
	Optional<LocalDate> latestDonation(UUID donorId);

	/** Withdraws the donor's unanswered matches on open requests. Answered ones stay. */
	@Modifying(flushAutomatically = true)
	@Query("""
			delete from RequestMatch m
			where m.donorId = :donorId and m.status = com.bloodlink.matching.MatchStatus.PENDING
			  and m.requestId in (
			    select r.id from BloodRequest r where r.status = com.bloodlink.request.RequestStatus.OPEN)
			""")
	int deletePendingOnOpenRequests(UUID donorId);

	/** Withdraws every unanswered match on a hospital's open requests. Answered ones stay. */
	@Modifying(flushAutomatically = true)
	@Query("""
			delete from RequestMatch m
			where m.status = com.bloodlink.matching.MatchStatus.PENDING
			  and m.requestId in (
			    select r.id from BloodRequest r
			    where r.hospitalId = :hospitalId and r.status = com.bloodlink.request.RequestStatus.OPEN)
			""")
	int deletePendingOnHospitalRequests(UUID hospitalId);

	/** Withdraws the donor's unanswered matches on open requests outside their district or blood group. */
	@Modifying(flushAutomatically = true)
	@Query("""
			delete from RequestMatch m
			where m.donorId = :donorId and m.status = com.bloodlink.matching.MatchStatus.PENDING
			  and m.requestId in (
			    select r.id from BloodRequest r
			    join Hospital h on h.id = r.hospitalId
			    where r.status = com.bloodlink.request.RequestStatus.OPEN
			      and (h.district <> :district or r.bloodGroup not in :patientGroups))
			""")
	int deletePendingThatNoLongerFit(UUID donorId, District district, Collection<BloodGroup> patientGroups);

}
