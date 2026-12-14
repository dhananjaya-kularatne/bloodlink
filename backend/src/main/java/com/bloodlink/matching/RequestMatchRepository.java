package com.bloodlink.matching;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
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

}
