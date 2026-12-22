package io.mosip.kernal.auditmanager.test;

import static org.junit.Assert.assertNotNull;

import java.time.LocalDateTime;

import org.junit.Test;
import org.springframework.data.jpa.domain.Specification;

import io.mosip.kernel.auditmanager.entity.Audit;
import io.mosip.kernel.auditmanager.repository.AuditSearchSpec;

public class AuditSearchSpecTest {

	@Test
	public void ofWithAllFilters() {
		Specification<Audit> spec = AuditSearchSpec.of(LocalDateTime.of(2026, 12, 1, 0, 0),
				LocalDateTime.of(2026, 12, 2, 0, 0), "user", "prereg", "%login%");
		assertNotNull(spec);
	}

	@Test
	public void ofWithRangeOnly() {
		assertNotNull(AuditSearchSpec.of(LocalDateTime.of(2026, 12, 1, 0, 0), LocalDateTime.of(2026, 12, 2, 0, 0),
				null, null, null));
	}
}
