package io.mosip.kernel.auditmanager.util;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Normalizes dashboard search input for any Unicode language and for safe
 * {@code LIKE} against PostgreSQL, Oracle, or H2. Criteria still bind values as
 * parameters (SQL injection cannot change the statement). {@code %} / {@code _}
 * are escaped rather than stripped so a user can search those characters.
 */
public final class AuditSearchText {

	/** SQL-standard {@code LIKE … ESCAPE} character (portable; not {@code \}). */
	public static final char LIKE_ESCAPE = '!';

	/** Max code points for {@code q}, {@code eventType}, {@code applicationId}. */
	public static final int MAX_CHARS = 64;

	private AuditSearchText() {
	}

	/**
	 * NFC, control-stripped, {@link Locale#ROOT} lowercased token, or {@code null}.
	 * Used for exact filters ({@code event_type}, {@code app_id}).
	 *
	 * @param raw query parameter
	 * @return comparable token or {@code null}
	 */
	public static String exact(String raw) {
		String cleaned = normalize(raw);
		return cleaned == null ? null : cleaned.toLowerCase(Locale.ROOT);
	}

	/**
	 * Contains-match {@code LIKE} pattern {@code %term%} with {@link #LIKE_ESCAPE},
	 * or {@code null}.
	 *
	 * @param raw search box text (any language)
	 * @return escaped pattern or {@code null}
	 */
	public static String likeContains(String raw) {
		String cleaned = normalize(raw);
		if (cleaned == null) {
			return null;
		}
		return "%" + escapeLike(cleaned.toLowerCase(Locale.ROOT)) + "%";
	}

	/**
	 * Unicode NFC, drop ISO controls / bidi overrides / BOM, trim, cap
	 * {@link #MAX_CHARS} code points. Letters in any script are kept.
	 *
	 * @param raw user input
	 * @return cleaned text or {@code null}
	 */
	public static String normalize(String raw) {
		if (raw == null || raw.isBlank()) {
			return null;
		}
		String nfc = Normalizer.normalize(raw, Normalizer.Form.NFC);
		StringBuilder sb = new StringBuilder(nfc.length());
		nfc.codePoints().forEach(cp -> {
			if (keepCodePoint(cp)) {
				sb.appendCodePoint(cp);
			}
		});
		String trimmed = sb.toString().trim();
		if (trimmed.isEmpty()) {
			return null;
		}
		int cps = trimmed.codePointCount(0, trimmed.length());
		if (cps > MAX_CHARS) {
			return trimmed.substring(0, trimmed.offsetByCodePoints(0, MAX_CHARS));
		}
		return trimmed;
	}

	static String escapeLike(String value) {
		StringBuilder sb = new StringBuilder(value.length() + 8);
		for (int i = 0; i < value.length(); i++) {
			char c = value.charAt(i);
			if (c == LIKE_ESCAPE || c == '%' || c == '_') {
				sb.append(LIKE_ESCAPE);
			}
			sb.append(c);
		}
		return sb.toString();
	}

	private static boolean keepCodePoint(int cp) {
		if (Character.isISOControl(cp) || cp == 0xFEFF || cp == 0xFFFE || cp == 0xFFFF) {
			return false;
		}
		return !isBidiOverride(cp);
	}

	/** Trojan-source / overlay controls; Arabic/Hebrew letters are not these. */
	private static boolean isBidiOverride(int cp) {
		return (cp >= 0x202A && cp <= 0x202E) || (cp >= 0x2066 && cp <= 0x2069);
	}
}
