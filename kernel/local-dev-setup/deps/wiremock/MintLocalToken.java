import java.io.FileInputStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.cert.Certificate;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.Enumeration;

/**
 * Signs a local IAM JWT with the id-repository PKCS12 keystore and writes the
 * WireMock stubs the audit UI uses for local login.
 *
 * <p>The private key stays in the keystore. This program writes only the public
 * JWKS and the signed token into WireMock mappings.
 */
public final class MintLocalToken {

	private static final String KID = "audit-local-sig";
	private static final String ISSUER = "http://localhost:8082/auth/realms/mosip";

	private MintLocalToken() {
	}

	public static void main(String[] args) throws Exception {
		if (args.length != 2) {
			System.err.println("usage: MintLocalToken <keystore.p12> <mappings-dir>");
			System.exit(2);
		}
		String pass = System.getenv().getOrDefault("AUDIT_LOCAL_KEYSTORE_PASS", "1234");
		Path keystore = Path.of(args[0]);
		Path mappings = Path.of(args[1]);
		if (!Files.isRegularFile(keystore)) {
			System.err.println("error: keystore not found: " + keystore);
			System.exit(1);
		}
		KeyStore store = KeyStore.getInstance("PKCS12");
		try (FileInputStream in = new FileInputStream(keystore.toFile())) {
			store.load(in, pass.toCharArray());
		}
		String alias = firstKeyAlias(store);
		PrivateKey privateKey = (PrivateKey) store.getKey(alias, pass.toCharArray());
		Certificate certificate = store.getCertificate(alias);
		if (!(certificate.getPublicKey() instanceof RSAPublicKey rsa) || privateKey == null) {
			System.err.println("error: keystore alias " + alias + " is not an RSA key pair");
			System.exit(1);
			return;
		}
		RSAPublicKey publicKey = rsa;
		long now = Instant.now().getEpochSecond();
		long exp = now + 10L * 365 * 24 * 60 * 60;
		String header = b64("{\"alg\":\"RS256\",\"typ\":\"JWT\",\"kid\":\"" + KID + "\"}");
		String payload = b64("{"
				+ "\"exp\":" + exp + ","
				+ "\"iat\":" + now + ","
				+ "\"jti\":\"local-iam-audit-" + now + "\","
				+ "\"iss\":\"" + ISSUER + "\","
				+ "\"aud\":[\"account\",\"mosip-admin-client\"],"
				+ "\"sub\":\"audit-local\","
				+ "\"typ\":\"Bearer\","
				+ "\"azp\":\"mosip-admin-client\","
				+ "\"name\":\"Audit Local\","
				+ "\"preferred_username\":\"audit-local\","
				+ "\"clientId\":\"mosip-admin-client\","
				+ "\"realm_access\":{\"roles\":[\"GLOBAL_ADMIN\",\"ZONAL_ADMIN\",\"offline_access\"]},"
				+ "\"scope\":\"openid profile email\""
				+ "}");
		String signingInput = header + "." + payload;
		Signature signature = Signature.getInstance("SHA256withRSA");
		signature.initSign(privateKey);
		signature.update(signingInput.getBytes(StandardCharsets.US_ASCII));
		String token = signingInput + "." + b64(signature.sign());
		signature.initVerify(publicKey);
		signature.update(signingInput.getBytes(StandardCharsets.US_ASCII));
		if (!signature.verify(Base64.getUrlDecoder().decode(token.substring(token.lastIndexOf('.') + 1)))) {
			System.err.println("error: signed token did not verify");
			System.exit(1);
		}
		Files.createDirectories(mappings);
		String n = b64(unsigned(publicKey.getModulus()));
		String e = b64(unsigned(publicKey.getPublicExponent()));
		Files.writeString(mappings.resolve("oidc-certs.json"), certsMapping(n, e));
		Files.writeString(mappings.resolve("auth-client-token.json"), tokenMapping(token, exp));
		System.out.println("minted kid=" + KID + " alias=" + alias + " mappings=" + mappings.toAbsolutePath());
	}

	private static String firstKeyAlias(KeyStore store) throws Exception {
		Enumeration<String> aliases = store.aliases();
		while (aliases.hasMoreElements()) {
			String alias = aliases.nextElement();
			if (store.isKeyEntry(alias)) {
				return alias;
			}
		}
		throw new IllegalStateException("keystore has no private key entry");
	}

	private static byte[] unsigned(BigInteger value) {
		byte[] raw = value.toByteArray();
		if (raw.length > 1 && raw[0] == 0) {
			return Arrays.copyOfRange(raw, 1, raw.length);
		}
		return raw;
	}

	private static String b64(String value) {
		return b64(value.getBytes(StandardCharsets.UTF_8));
	}

	private static String b64(byte[] value) {
		return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
	}

	private static String certsMapping(String n, String e) {
		return """
				{
				  "request": {
				    "method": "GET",
				    "urlPathPattern": "/auth/realms/.*/protocol/openid-connect/certs"
				  },
				  "response": {
				    "status": 200,
				    "headers": { "Content-Type": "application/json" },
				    "jsonBody": {
				      "keys": [{
				        "kty": "RSA",
				        "use": "sig",
				        "alg": "RS256",
				        "kid": "%s",
				        "n": "%s",
				        "e": "%s"
				      }]
				    }
				  }
				}
				""".formatted(KID, n, e);
	}

	private static String tokenMapping(String token, long exp) {
		return """
				{
				  "request": {
				    "method": "POST",
				    "urlPath": "/v1/authmanager/authenticate/clientidsecretkey"
				  },
				  "response": {
				    "status": 200,
				    "headers": { "Content-Type": "application/json" },
				    "jsonBody": {
				      "id": "io.mosip.kernel.authmanager",
				      "version": "v1.0",
				      "responsetime": "2026-12-15T00:00:00.000Z",
				      "metadata": null,
				      "response": {
				        "token": "%s",
				        "refreshToken": null,
				        "expiryTime": %d,
				        "refreshExpiryTime": null
				      },
				      "errors": null
				    }
				  }
				}
				""".formatted(token, exp * 1000);
	}
}
