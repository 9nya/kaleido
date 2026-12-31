import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.kaleido.license.LicenseToken;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Checks the mod-side token verifier (dev.kaleido.license.LicenseToken) against vectors produced by
 * test/make-token-vectors.mjs from the live license server, plus the offline grace window rules.
 *
 * Usage: java -cp "<gson.jar>;<classes>;." TokenCheck <vectors.json>
 */
public final class TokenCheck {
    private static int passed, failed;

    private static void check(String name, boolean ok) {
        check(name, ok, "");
    }

    private static void check(String name, boolean ok, String detail) {
        if (ok) {
            passed++;
            System.out.println("  PASS  " + name);
        } else {
            failed++;
            System.out.println("  FAIL  " + name + (detail == null || detail.isEmpty() ? "" : "  (" + detail + ")"));
        }
    }

    public static void main(String[] args) throws Exception {
        String text = Files.readString(Path.of(args[0]));
        JsonObject root = JsonParser.parseString(text).getAsJsonObject();
        long now = root.get("now").getAsLong();
        long nowMs = System.currentTimeMillis();

        System.out.println("Token verifier (mod side)");
        JsonArray vectors = root.getAsJsonArray("vectors");
        for (int i = 0; i < vectors.size(); i++) {
            JsonObject v = vectors.get(i).getAsJsonObject();
            String name = v.get("name").getAsString();
            String token = v.get("token").getAsString();
            String installId = v.get("installId").getAsString();
            String expect = v.get("expect").getAsString();
            String got;
            try {
                LicenseToken.Claims c = LicenseToken.verify(token, installId, now);
                got = "OK(" + c.licenseId() + ")";
            } catch (LicenseToken.InvalidTokenException e) {
                got = e.failure.name();
            }
            boolean ok = expect.equals("OK") ? got.startsWith("OK") : expect.equals(got);
            check(name + " -> " + expect, ok, "got " + got);
        }

        System.out.println("Offline grace (3 days)");
        check("checked 1 minute ago is inside grace", LicenseToken.withinGrace(nowMs - 60_000L, nowMs));
        check("checked 2 days 23 h ago is inside grace", LicenseToken.withinGrace(nowMs - (LicenseToken.GRACE_MS - 3_600_000L), nowMs));
        check("exactly 3 days ago is still inside grace", LicenseToken.withinGrace(nowMs - LicenseToken.GRACE_MS, nowMs));
        check("3 days + 1 ms ago is outside grace", !LicenseToken.withinGrace(nowMs - LicenseToken.GRACE_MS - 1L, nowMs));
        check("never checked is outside grace", !LicenseToken.withinGrace(0L, nowMs));
        check("grace constant is 3 days", LicenseToken.GRACE_MS == 3L * 24 * 3600 * 1000);

        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }
}
