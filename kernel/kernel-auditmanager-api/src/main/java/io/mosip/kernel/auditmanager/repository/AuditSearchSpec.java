package io.mosip.kernel.auditmanager.repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import io.mosip.kernel.auditmanager.entity.Audit;
import io.mosip.kernel.auditmanager.util.AuditSearchText;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

/**
 * Dialect-portable search predicate for {@link Audit}. Hibernate renders
 * {@code LOWER}/{@code LIKE}/{@code BETWEEN} for the active database (PostgreSQL,
 * Oracle, H2, …). Optional filters are omitted so bind parameters are never
 * wrapped in {@code lower(?)} (that is not portable).
 */
public final class AuditSearchSpec {

	private static final List<String> LIKE_FIELDS = List.of("uuid", "eventId", "eventName", "eventType", "applicationId",
			"applicationName", "moduleName", "moduleId", "sessionUserId", "sessionUserName", "createdBy", "hostName",
			"hostIp", "id", "idType", "description");

	private AuditSearchSpec() {
	}

	/**
	 * {@code log_dtimes} in {@code [from, to]}, optional exact type/app, optional
	 * {@code LIKE} pattern {@code q} on log id, names, type, app, module, user, host, ref, description
	 * (already escaped; {@link AuditSearchText#LIKE_ESCAPE}).
	 *
	 * @param from          inclusive lower bound
	 * @param to            inclusive upper bound
	 * @param eventType     lowercase {@code event_type} or {@code null}
	 * @param applicationId lowercase {@code app_id} or {@code null}
	 * @param q             escaped {@code %term%} or {@code null}
	 * @return specification for {@link org.springframework.data.jpa.repository.JpaSpecificationExecutor}
	 */
	public static Specification<Audit> of(LocalDateTime from, LocalDateTime to, String eventType,
			String applicationId, String q) {
		return (root, query, cb) -> {
			List<Predicate> parts = new ArrayList<>();
			parts.add(cb.between(root.get("createdAt"), from, to));
			if (eventType != null) {
				parts.add(cb.equal(cb.lower(root.get("eventType")), eventType));
			}
			if (applicationId != null) {
				parts.add(cb.equal(cb.lower(root.get("applicationId")), applicationId));
			}
			if (q != null) {
				parts.add(cb.or(likeAny(cb, root, q)));
			}
			return cb.and(parts.toArray(Predicate[]::new));
		};
	}

	private static Predicate[] likeAny(CriteriaBuilder cb, Root<Audit> root, String q) {
		Predicate[] likes = new Predicate[LIKE_FIELDS.size()];
		for (int i = 0; i < LIKE_FIELDS.size(); i++) {
			likes[i] = cb.like(cb.lower(root.get(LIKE_FIELDS.get(i))), q, AuditSearchText.LIKE_ESCAPE);
		}
		return likes;
	}
}
