package dev.kaleido.license;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.kaleido.KaleidoClient;
import dev.kaleido.State;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * License state and the two server calls the mod ever makes.
 *
 * Data kept on disk (config/kaleido-license.json): a random install ID, the signed token and the
 * time of the last successful check. The license key itself is never stored.
 * Requests to the server contain only the key (on activation), the token and the install ID.
 *
 * Without a valid license every feature is off. The mod still starts and never crashes because
 * of the license: errors only change the status message.
 */
public final class License {
    private License() {}

    /** License server (Cloudflare Worker, see license-server/). */
    public static final String SERVER = "https://kaleido-license.kaleido-9nya.workers.dev";

    /** Offline grace: a token checked less than 3 days ago keeps working without a connection. */
    public static final long GRACE_MS = LicenseToken.GRACE_MS;

    /** How often the license is re-checked with the server while the game runs. */
    private static final long REFRESH_MS = 30L * 60L * 1000L;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy").withZone(ZoneOffset.UTC);

    public enum Status {
        CHECKING, ACTIVATED, GRACE, NOT_ACTIVATED, EXPIRED, REVOKED, DEVICE_RESET,
        INVALID_KEY, DEVICE_LIMIT, RATE_LIMITED, SERVER_ERROR, OFFLINE_EXPIRED
    }

    private static volatile Status status = Status.NOT_ACTIVATED;
    private static volatile String detail = "";
    private static volatile boolean busy;
    private static volatile boolean serverChecked;

    private static String installId = "";
    private static String token = "";
    private static long lastValidatedMs;
    private static long expiresAtSec;
    private static long lastCheckAttemptMs;
    private static boolean loaded;

    private static ExecutorService executor;
    private static HttpClient http;
    private static Path file;

    private static final class Saved {
        String installId;
        String token;
        long lastValidated;
    }

    // ------------------------------------------------------------------ state

    /** True only when the license is valid and (within the offline grace window). Features check this. */
    public static boolean isLicensed() {
        Status s = status;
        return s == Status.ACTIVATED || s == Status.GRACE;
    }

    public static Status status() {
        return status;
    }

    public static boolean isBusy() {
        return busy;
    }

    public static long expiresAtSec() {
        return expiresAtSec;
    }

    public static String installId() {
        return installId;
    }

    public static String statusTitle() {
        switch (status) {
            case ACTIVATED: return "Activated";
            case GRACE: return "Activated (offline)";
            case CHECKING: return "Checking...";
            case EXPIRED: return "License expired";
            case REVOKED: return "License revoked";
            case DEVICE_RESET: return "Devices were reset";
            case INVALID_KEY: return "Key not found";
            case DEVICE_LIMIT: return "Device limit reached";
            case RATE_LIMITED: return "Too many attempts";
            case SERVER_ERROR: return "Server unreachable";
            case OFFLINE_EXPIRED: return "Offline grace ended";
            default: return "Not activated";
        }
    }

    public static String statusDetail() {
        long now = System.currentTimeMillis();
        switch (status) {
            case ACTIVATED: {
                long d = daysLeft(now);
                return "All features are on. This license is valid until " + DATE.format(Instant.ofEpochSecond(expiresAtSec))
                        + " (" + d + (d == 1 ? " day" : " days") + " left).";
            }
            case GRACE: {
                long d = daysLeft(now);
                long graced = Math.max(0L, GRACE_MS - (now - lastValidatedMs)) / 3600000L;
                return "All features are on. Valid until " + DATE.format(Instant.ofEpochSecond(expiresAtSec))
                        + " (" + d + (d == 1 ? " day" : " days") + " left). Last online check was " + (graced / 24) + " d " + (graced % 24) + " h ago"
                        + " - offline use works for up to 3 days between checks.";
            }
            case CHECKING:
                return "Talking to the license server...";
            case NOT_ACTIVATED:
                return detail.isEmpty() ? "Enter your license key to turn on Kaleido. All features are off until then." : detail;
            default:
                return detail;
        }
    }

    private static long daysLeft(long nowMs) {
        return Math.max(0L, (expiresAtSec * 1000L - nowMs) / 86400000L);
    }

    // ------------------------------------------------------------------ persistence

    private static Path file() {
        if (file == null) file = FabricLoader.getInstance().getConfigDir().resolve("kaleido-license.json");
        return file;
    }

    /** Loads the saved install ID and token. Safe to call once at startup; never throws. */
    public static void load() {
        try {
            Saved saved = null;
            Path f = file();
            if (Files.exists(f)) {
                try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
                    saved = GSON.fromJson(r, Saved.class);
                }
            }
            installId = saved != null && saved.installId != null && !saved.installId.isBlank() ? saved.installId : "";
            token = saved != null && saved.token != null ? saved.token : "";
            lastValidatedMs = saved != null ? saved.lastValidated : 0L;
            if (installId.isEmpty()) {
                installId = UUID.randomUUID().toString();
            }
            lastCheckAttemptMs = 0L;
            serverChecked = false;
            busy = false;
            loaded = true;
            evaluate();
            save();
        } catch (Throwable t) {
            loaded = true;
            status = Status.NOT_ACTIVATED;
            detail = "";
            KaleidoClient.LOGGER.warn("Kaleido license: could not load local license file: {}", t.getClass().getSimpleName());
        }
    }

    private static void save() {
        try {
            Path f = file();
            if (f.getParent() != null) Files.createDirectories(f.getParent());
            Saved s = new Saved();
            s.installId = installId;
            s.token = token;
            s.lastValidated = lastValidatedMs;
            try (Writer w = Files.newBufferedWriter(f, StandardCharsets.UTF_8)) {
                GSON.toJson(s, w);
            }
        } catch (Throwable t) {
            KaleidoClient.LOGGER.warn("Kaleido license: could not save local license file: {}", t.getClass().getSimpleName());
        }
    }

    // ------------------------------------------------------------------ local checks

    private static void set(Status s, String why) {
        if (s != status) KaleidoClient.LOGGER.info("Kaleido license: {}", s);
        status = s;
        detail = why == null ? "" : why;
    }

    /** Re-checks the saved token locally (signature, install ID, expiry, grace window). */
    private static void evaluate() {
        long now = System.currentTimeMillis();
        if (token == null || token.isEmpty()) {
            set(Status.NOT_ACTIVATED, "");
            return;
        }
        try {
            LicenseToken.Claims c = LicenseToken.verify(token, installId, now / 1000L);
            expiresAtSec = c.expiresAt();
            if (!LicenseToken.withinGrace(lastValidatedMs, now)) {
                set(Status.OFFLINE_EXPIRED, "Kaleido could not check your license for more than 3 days. Connect to the internet so it can check again.");
                return;
            }
            if (serverChecked) set(Status.ACTIVATED, "");
            else set(Status.GRACE, "");
        } catch (LicenseToken.InvalidTokenException e) {
            if (e.failure == LicenseToken.Failure.EXPIRED) {
                set(Status.EXPIRED, "This license ended on " + DATE.format(Instant.ofEpochSecond(expiresAtSec)) + ". Enter a new key to continue.");
            } else {
                token = "";
                lastValidatedMs = 0L;
                save();
                set(Status.NOT_ACTIVATED, "The saved license is not valid for this installation. Enter your key again.");
            }
        } catch (Throwable t) {
            set(Status.NOT_ACTIVATED, "");
        }
    }

    // ------------------------------------------------------------------ server calls

    private static HttpClient http() {
        if (http == null) http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NORMAL).build();
        return http;
    }

    private static ExecutorService executor() {
        if (executor == null) {
            executor = Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "Kaleido-License");
                t.setDaemon(true);
                return t;
            });
        }
        return executor;
    }

    private static final class Resp {
        int status;
        String token;
        String error;
    }

    private static Resp post(String path, String json) throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder(URI.create(SERVER + path))
                .timeout(Duration.ofSeconds(12))
                .header("content-type", "application/json")
                .header("user-agent", "Kaleido/" + KaleidoClient.VERSION)
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> res = http().send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        Resp out = new Resp();
        out.status = res.statusCode();
        try {
            com.google.gson.JsonObject o = com.google.gson.JsonParser.parseString(res.body()).getAsJsonObject();
            if (o.has("token") && !o.get("token").isJsonNull()) out.token = o.get("token").getAsString();
            if (o.has("error") && !o.get("error").isJsonNull()) out.error = o.get("error").getAsString();
        } catch (Throwable ignored) {
            // non-JSON answer: status code is still usable
        }
        return out;
    }

    private static void onMainThread(Runnable r) {
        try {
            Minecraft.getInstance().execute(r);
        } catch (Throwable t) {
            r.run();
        }
    }

    private static void finish() {
        busy = false;
        onMainThread(State::recompute);
    }

    /** Turns a server error code into a user readable status. */
    private static void fail(Resp r, boolean activating) {
        String code = r.error == null ? "" : r.error;
        switch (code) {
            case "invalid_key":
                set(Status.INVALID_KEY, "This key does not exist. Check the key and try again.");
                break;
            case "revoked":
                clearToken();
                set(Status.REVOKED, "This key was revoked. Enter another key or contact the seller.");
                break;
            case "expired":
                clearToken();
                set(Status.EXPIRED, "This key has expired. Enter a new key to continue.");
                break;
            case "device_limit":
                set(Status.DEVICE_LIMIT, "This key is already active on 2 devices. Ask the seller to reset it, or use the key on the same device.");
                break;
            case "device_reset":
                clearToken();
                set(Status.DEVICE_RESET, "This device was removed from the license. Enter your key again to activate it.");
                break;
            case "rate_limited":
                set(Status.RATE_LIMITED, "Too many attempts. Wait a minute and try again.");
                break;
            case "invalid_token":
                clearToken();
                set(Status.NOT_ACTIVATED, "The saved license is not valid anymore. Enter your key again.");
                break;
            case "invalid_install_id":
                set(Status.SERVER_ERROR, "The license server rejected the request. Restart the game and try again.");
                break;
            default:
                set(Status.SERVER_ERROR, "The license server returned an error (HTTP " + r.status + "). Try again in a moment.");
                break;
        }
        if (activating && status == Status.NOT_ACTIVATED && detail.isEmpty()) detail = "";
    }

    private static void clearToken() {
        token = "";
        lastValidatedMs = 0L;
        serverChecked = false;
        save();
    }

    private static void acceptToken(String newToken) {
        token = newToken;
        long now = System.currentTimeMillis();
        lastValidatedMs = now;
        lastCheckAttemptMs = now;
        serverChecked = true;
        try {
            expiresAtSec = LicenseToken.verify(token, installId, now / 1000L).expiresAt();
        } catch (Throwable ignored) {
            // evaluate() below reports the details
        }
        save();
        evaluate();
    }

    /** Activates this installation with a license key. Runs on a background thread; never throws. */
    public static void activateAsync(String key) {
        if (busy) return;
        String k = key == null ? "" : key.trim();
        if (k.isEmpty()) {
            set(Status.INVALID_KEY, "Enter a license key first.");
            return;
        }
        if (k.length() > 64) k = k.substring(0, 64);
        final String keyToSend = k;
        busy = true;
        set(Status.CHECKING, "Talking to the license server...");
        onMainThread(State::recompute);
        try {
            executor().submit(() -> {
                try {
                    com.google.gson.JsonObject body = new com.google.gson.JsonObject();
                    body.addProperty("key", keyToSend);
                    body.addProperty("installId", installId);
                    Resp r = post("/activate", body.toString());
                    lastCheckAttemptMs = System.currentTimeMillis();
                    if (r.status == 200 && r.token != null) {
                        acceptToken(r.token);
                    } else {
                        fail(r, true);
                    }
                } catch (Throwable t) {
                    set(Status.SERVER_ERROR, "Cannot reach the license server. Check your internet connection and try again.");
                } finally {
                    finish();
                }
            });
        } catch (Throwable t) {
            finish();
        }
    }

    /** Re-checks the license with the server. On network errors the offline grace window applies. */
    public static void refreshAsync(boolean force) {
        if (busy || !loaded) return;
        final String t = token;
        if (t == null || t.isEmpty()) return;
        long now = System.currentTimeMillis();
        if (!force && now - lastCheckAttemptMs < REFRESH_MS) return;
        busy = true;
        try {
            executor().submit(() -> {
                try {
                    com.google.gson.JsonObject body = new com.google.gson.JsonObject();
                    body.addProperty("token", t);
                    body.addProperty("installId", installId);
                    Resp r = post("/validate", body.toString());
                    lastCheckAttemptMs = System.currentTimeMillis();
                    if (r.status == 200 && r.token != null) {
                        acceptToken(r.token);
                    } else if (r.status == 400 || r.status == 401 || r.status == 403 || r.status == 429) {
                        fail(r, false);
                    } else {
                        // Server hiccup: keep the current state, the grace window decides.
                        evaluate();
                    }
                } catch (Throwable e) {
                    // Offline or unreachable: keep using the token until the grace window ends.
                    lastCheckAttemptMs = System.currentTimeMillis();
                    evaluate();
                } finally {
                    finish();
                }
            });
        } catch (Throwable e) {
            busy = false;
        }
    }

    /** Called from the client tick. Schedules periodic checks; does nothing offline. */
    public static void tick() {
        if (!loaded || busy) return;
        long now = System.currentTimeMillis();
        if (token != null && !token.isEmpty() && now - lastCheckAttemptMs >= REFRESH_MS) {
            refreshAsync(false);
        }
    }
}
