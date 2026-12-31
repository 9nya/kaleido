package dev.kaleido.license;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * Verifies the signed license tokens issued by the Kaleido license server.
 * Token format: base64url(payload JSON) "." base64url(64-byte Ed25519 signature).
 * Payload: { v: 1, lid: license id, iid: install id, iat: issued at, exp: expires at } (unix seconds).
 *
 * This class has no Minecraft dependencies so it can be tested on its own.
 */
public final class LicenseToken {
    private LicenseToken() {}

    /** Ed25519 public key (SPKI DER, base64). The matching private key never leaves the server. */
    public static final String PUBLIC_KEY_B64 = "MCowBQYDK2VwAyEA4cjUWYgZ5fuvL0i+IJUBEJ4ook2wZ+oTOithFdAbFZI=";

    public record Claims(int licenseId, String installId, long issuedAt, long expiresAt) {}

    /** Offline grace: a token checked less than 3 days ago keeps working without a connection. */
    public static final long GRACE_MS = 3L * 24L * 60L * 60L * 1000L;

    /** True while the last successful server check is inside the 3-day offline grace window. */
    public static boolean withinGrace(long lastValidatedMs, long nowMs) {
        return lastValidatedMs > 0L && nowMs - lastValidatedMs <= GRACE_MS;
    }

    public enum Failure { MALFORMED, BAD_SIGNATURE, BAD_VERSION, WRONG_INSTALL, EXPIRED }

    public static final class InvalidTokenException extends Exception {
        public final Failure failure;

        InvalidTokenException(Failure failure, String message) {
            super(message);
            this.failure = failure;
        }
    }

    private static PublicKey key() throws Exception {
        return KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(PUBLIC_KEY_B64)));
    }

    /**
     * Checks the signature, the install ID binding and the expiry.
     *
     * @throws InvalidTokenException when the token is not valid for this install at this time
     */
    public static Claims verify(String token, String expectedInstallId, long nowSeconds) throws InvalidTokenException {
        if (token == null || token.isEmpty()) throw new InvalidTokenException(Failure.MALFORMED, "missing token");
        String[] parts = token.split("\\.", -1);
        if (parts.length != 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
            throw new InvalidTokenException(Failure.MALFORMED, "bad token shape");
        }
        JsonObject payload;
        try {
            byte[] body = parts[0].getBytes(StandardCharsets.US_ASCII);
            byte[] sig = Base64.getUrlDecoder().decode(parts[1]);
            Signature verifier = Signature.getInstance("Ed25519");
            verifier.initVerify(key());
            verifier.update(body);
            if (!verifier.verify(sig)) throw new InvalidTokenException(Failure.BAD_SIGNATURE, "bad signature");
            payload = JsonParser.parseString(new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (InvalidTokenException e) {
            throw e;
        } catch (Exception e) {
            throw new InvalidTokenException(Failure.MALFORMED, "cannot read token");
        }
        try {
            if (!payload.has("v") || payload.get("v").getAsInt() != 1) {
                throw new InvalidTokenException(Failure.BAD_VERSION, "unsupported token version");
            }
            int licenseId = payload.get("lid").getAsInt();
            String installId = payload.get("iid").getAsString();
            long issuedAt = payload.get("iat").getAsLong();
            long expiresAt = payload.get("exp").getAsLong();
            if (expectedInstallId == null || !expectedInstallId.equals(installId)) {
                throw new InvalidTokenException(Failure.WRONG_INSTALL, "token belongs to another installation");
            }
            if (expiresAt <= nowSeconds) {
                throw new InvalidTokenException(Failure.EXPIRED, "license expired");
            }
            return new Claims(licenseId, installId, issuedAt, expiresAt);
        } catch (InvalidTokenException e) {
            throw e;
        } catch (Exception e) {
            throw new InvalidTokenException(Failure.MALFORMED, "bad token fields");
        }
    }
}
