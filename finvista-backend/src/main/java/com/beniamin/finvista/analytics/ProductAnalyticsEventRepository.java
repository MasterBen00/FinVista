package com.beniamin.finvista.analytics;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductAnalyticsEventRepository extends JpaRepository<ProductAnalyticsEvent, UUID> {
	@Query("""
		select e.eventName as eventName, count(e.id) as total
		from ProductAnalyticsEvent e
		where e.occurredAt between :fromAt and :toAt
		group by e.eventName
		order by count(e.id) desc
		""")
	List<EventCountRow> countByEventBetween(
		@Param("fromAt") Instant fromAt,
		@Param("toAt") Instant toAt
	);

	@Query("""
		select e.eventName as eventName, count(distinct e.user.id) as total
		from ProductAnalyticsEvent e
		where e.eventName in :eventNames
		and e.occurredAt between :fromAt and :toAt
		group by e.eventName
		""")
	List<EventCountRow> countDistinctUsersByEventNames(
		@Param("eventNames") Collection<String> eventNames,
		@Param("fromAt") Instant fromAt,
		@Param("toAt") Instant toAt
	);

	interface EventCountRow {
		String getEventName();
		Long getTotal();
	}
}
