package io.mosip.kernal.auditmanager.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import io.mosip.kernel.auditmanager.util.AuditSearchText;

public class AuditSearchTextTest {

	@Test
	public void blankIsNull() {
		assertNull(AuditSearchText.exact(null));
		assertNull(AuditSearchText.exact("  "));
		assertNull(AuditSearchText.likeContains(null));
		assertNull(AuditSearchText.likeContains("\n\t"));
	}

	@Test
	public void exactLowercasesWithRootLocale() {
		assertEquals("user", AuditSearchText.exact(" USER "));
	}

	@Test
	public void likeContainsWrapsAndLowercases() {
		assertEquals("%login%", AuditSearchText.likeContains(" Login "));
	}

	@Test
	public void likeEscapesWildcardsAndEscapeChar() {
		assertEquals("%!%kafka!_!!x%", AuditSearchText.likeContains("%kafka_!x"));
	}

	@Test
	public void sqlFragmentsStayLiteral() {
		assertEquals("%' or 1=1--%", AuditSearchText.likeContains("' OR 1=1--"));
	}

	@Test
	public void arabicHindiCjkAndFrenchKept() {
		assertEquals("%مرحبا%", AuditSearchText.likeContains("مرحبا"));
		assertEquals("%नमस्ते%", AuditSearchText.likeContains("नमस्ते"));
		assertEquals("%审计%", AuditSearchText.likeContains("审计"));
		assertEquals("%événement%", AuditSearchText.likeContains("Événement"));
	}

	@Test
	public void nfcComposingAcuteMatchesPrecomposed() {
		String decomposed = "e\u0301";
		assertEquals("%é%", AuditSearchText.likeContains(decomposed));
	}

	@Test
	public void stripsNulControlsBomAndBidiOverride() {
		assertEquals("ab", AuditSearchText.exact("a\0b\uFEFF\u202E"));
		assertNull(AuditSearchText.exact("\u0000\u202A"));
	}

	@Test
	public void capsAt64CodePoints() {
		String longTerm = "字".repeat(80);
		assertEquals(64, AuditSearchText.exact(longTerm).codePointCount(0, AuditSearchText.exact(longTerm).length()));
		assertTrue(AuditSearchText.likeContains(longTerm).startsWith("%"));
	}

	@Test
	public void normalizeKeepsZwjForIndic() {
		String withZwj = "क\u200Dष";
		assertEquals(withZwj, AuditSearchText.normalize(withZwj));
	}
}
