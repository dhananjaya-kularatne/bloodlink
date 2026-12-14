package com.bloodlink.matching;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface RequestMatchRepository extends JpaRepository<RequestMatch, UUID> {

	/** Rows of [request ID, number of matched donors], one per request that has matches. */
	@Query("""
			select m.requestId, count(m) from RequestMatch m
			where m.requestId in :requestIds
			group by m.requestId
			""")
	List<Object[]> countByRequestIds(Collection<UUID> requestIds);

}
