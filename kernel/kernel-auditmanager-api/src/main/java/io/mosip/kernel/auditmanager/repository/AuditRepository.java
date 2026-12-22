package io.mosip.kernel.auditmanager.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import io.mosip.kernel.auditmanager.entity.Audit;

/**
 * JPA access to {@code audit.app_audit_log}. Search/stats filter on
 * {@code log_dtimes} ({@link Audit#getCreatedAt()}), not {@code action_dtimes}.
 *
 * @author Dharmesh Khandelwal
 * @since 1.0.0
 */
public interface AuditRepository extends JpaRepository<Audit, String>, JpaSpecificationExecutor<Audit> {

	/**
	 * Page of events in {@code [from, to]} newest first.
	 *
	 * @param from     inclusive lower bound on {@code log_dtimes}
	 * @param to       exclusive-style upper bound (caller supplies {@code to})
	 * @param pageable page index and size
	 * @return matching page
	 */
	Page<Audit> findByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime from, LocalDateTime to, Pageable pageable);

	/**
	 * Same as {@link #findByCreatedAtBetweenOrderByCreatedAtDesc} filtered by event type.
	 *
	 * @param from      inclusive lower bound
	 * @param to        upper bound
	 * @param eventType case-insensitive {@code event_type}
	 * @param pageable  page
	 * @return matching page
	 */
	Page<Audit> findByCreatedAtBetweenAndEventTypeIgnoreCaseOrderByCreatedAtDesc(LocalDateTime from, LocalDateTime to,
			String eventType, Pageable pageable);

	/**
	 * Same as {@link #findByCreatedAtBetweenOrderByCreatedAtDesc} filtered by application id.
	 *
	 * @param from          inclusive lower bound
	 * @param to            upper bound
	 * @param applicationId case-insensitive {@code app_id}
	 * @param pageable      page
	 * @return matching page
	 */
	Page<Audit> findByCreatedAtBetweenAndApplicationIdIgnoreCaseOrderByCreatedAtDesc(LocalDateTime from,
			LocalDateTime to, String applicationId, Pageable pageable);

	/**
	 * Paged events in {@code [from, to]} with optional type, app, and free-text
	 * {@code q}. Uses {@link AuditSearchSpec} (JPA Criteria, any dialect).
	 *
	 * @param from          inclusive lower bound
	 * @param to            upper bound
	 * @param eventType     lowercase type or {@code null}
	 * @param applicationId lowercase app id or {@code null}
	 * @param q             lowercase {@code %term%} or {@code null}
	 * @param pageable      page (caller supplies {@code createdAt} desc sort)
	 * @return matching page
	 */
	default Page<Audit> searchPage(LocalDateTime from, LocalDateTime to, String eventType, String applicationId,
			String q, Pageable pageable) {
		return findAll(AuditSearchSpec.of(from, to, eventType, applicationId, q), pageable);
	}

	/**
	 * Counts grouped by {@code event_type} for the dashboard.
	 *
	 * @param from inclusive lower bound
	 * @param to   upper bound
	 * @return rows of {@code [eventType, count]}
	 */
	@Query("select a.eventType, count(a) from Audit a where a.createdAt between :from and :to group by a.eventType")
	List<Object[]> countByEventType(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

	/**
	 * Counts grouped by {@code app_id} for the dashboard.
	 *
	 * @param from inclusive lower bound
	 * @param to   upper bound
	 * @return rows of {@code [applicationId, count]}
	 */
	@Query("select a.applicationId, count(a) from Audit a where a.createdAt between :from and :to group by a.applicationId")
	List<Object[]> countByApplicationId(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

	/**
	 * Counts grouped by module name (falls back to {@code module_id}).
	 *
	 * @param from inclusive lower bound
	 * @param to   upper bound
	 * @return rows of {@code [module, count]}
	 */
	@Query("select coalesce(a.moduleName, a.moduleId), count(a) from Audit a where a.createdAt between :from and :to group by coalesce(a.moduleName, a.moduleId)")
	List<Object[]> countByModule(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

	/**
	 * Counts grouped by {@code event_name} for the dashboard.
	 *
	 * @param from inclusive lower bound
	 * @param to   upper bound
	 * @return rows of {@code [eventName, count]}
	 */
	@Query("select a.eventName, count(a) from Audit a where a.createdAt between :from and :to group by a.eventName")
	List<Object[]> countByEventName(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

	/**
	 * Raw {@code log_dtimes} values used to bucket hourly volume.
	 *
	 * @param from inclusive lower bound
	 * @param to   upper bound
	 * @return timestamps in the window
	 */
	@Query("select a.createdAt from Audit a where a.createdAt between :from and :to")
	List<LocalDateTime> findCreatedAtBetween(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
