package com.fireclient.auth;

import com.fireclient.FireClient;
import com.fireclient.ui.AutoLoginScreen;
import com.fireclient.ui.CrosshairEditorScreen;
import com.fireclient.ui.FireClientScreen;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.exceptions.AuthenticationException;
import com.mojang.authlib.exceptions.AuthenticationUnavailableException;
import com.mojang.authlib.minecraft.MinecraftSessionService;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.Session;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigInteger;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Asynchronous license verification manager for FireClient (Minecraft 1.21.4).
 *
 * Flow:
 * 1. Authenticates the active Minecraft session directly with Mojang via
 *    MinecraftSessionService#joinServer(UUID, accessToken, randomServerId).
 *    The accessToken is NEVER transmitted to the Cloudflare Worker, logged, or saved.
 * 2. Verifies the whitelist status with the Cloudflare Worker using only the
 *    normalized 32-char lowercase UUID (HTTP GET, 6-second timeout).
 * 3. Supports a verified-username offline fallback cache solely when a real network
 *    error occurs after the player has already passed online verification at least once.
 *    Whenever online connectivity is available, live verification is always enforced.
 */
public final class LicenseManager {

    public enum Status {
        CHECKING,
        AUTHORIZED,
        AUTHORIZED_OFFLINE_CACHE,
        CRACKED_OR_INVALID,
        NOT_WHITELISTED,
        EXPIRED,
        NETWORK_ERROR
    }

    private static final Logger LOGGER = LoggerFactory.getLogger("FireClient-Auth");
    private static final String VERIFY_ENDPOINT = "https://fireclient-auth.taodaivn2009.workers.dev/verify";
    private static final Duration HTTP_TIMEOUT = Duration.ofSeconds(6);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final ExecutorService AUTH_EXECUTOR = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "FireClient-License-Auth");
        thread.setDaemon(true);
        return thread;
    });

    private static volatile HttpClient httpClient;

    private static final AtomicBoolean VERIFYING = new AtomicBoolean(false);

    private static volatile Status status = Status.CHECKING;
    private static volatile String reason = "CHECKING";
    private static volatile String currentUuid = "";
    private static volatile String currentUsername = "";
    private static volatile boolean allowAllModules = false;
    private static volatile Set<String> allowedModules = Set.of();

    private LicenseManager() {
    }

    public static boolean isAuthorized() {
        Status s = status;
        return s == Status.AUTHORIZED || s == Status.AUTHORIZED_OFFLINE_CACHE;
    }

    public static boolean isModuleAllowed(String moduleId) {
        if (!isAuthorized() || moduleId == null) {
            return false;
        }
        if (allowAllModules) {
            return true;
        }
        return allowedModules.contains(moduleId.toLowerCase(Locale.ROOT));
    }

    public static boolean isOfflineCached() {
        return status == Status.AUTHORIZED_OFFLINE_CACHE;
    }

    public static boolean isVerifying() {
        return VERIFYING.get();
    }

    public static Status getStatus() {
        return status;
    }

    public static String getReason() {
        return reason;
    }

    public static String getCurrentUsername() {
        String name = currentUsername;
        if (name == null || name.isBlank()) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc != null && mc.getSession() != null && mc.getSession().getUsername() != null) {
                name = mc.getSession().getUsername();
                currentUsername = name;
            }
        }
        return name != null ? name : "";
    }

    /**
     * Returns the current player UUID in lowercase without hyphens.
     */
    public static String getDisplayUuid() {
        String id = currentUuid;
        if (id == null || id.isBlank()) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc != null && mc.getSession() != null) {
                UUID raw = mc.getSession().getUuidOrNull();
                if (raw != null) {
                    id = normalizeUuid(raw.toString());
                    currentUuid = id;
                }
            }
        }
        return (id != null && !id.isBlank()) ? id : "unavailable";
    }

    public static boolean copyUuidToClipboard(MinecraftClient client) {
        String uuid = getDisplayUuid();
        if (client == null || client.keyboard == null || uuid.isBlank() || "unavailable".equals(uuid)) {
            return false;
        }
        client.keyboard.setClipboard(uuid);
        return true;
    }

    public static String getReasonTranslationKey() {
        return switch (status) {
            case CHECKING -> "fireclient.license.reason.checking";
            case AUTHORIZED -> "fireclient.license.reason.authorized";
            case AUTHORIZED_OFFLINE_CACHE -> "fireclient.license.reason.offline_cache";
            case CRACKED_OR_INVALID -> "fireclient.license.reason.cracked_or_invalid";
            case NOT_WHITELISTED -> "fireclient.license.reason.not_whitelisted";
            case EXPIRED -> "fireclient.license.reason.expired";
            case NETWORK_ERROR -> "fireclient.license.reason.network_error";
        };
    }

    /**
     * Launches asynchronous license verification on a background thread.
     * Safe to invoke at client startup and from UI retry buttons without freezing rendering.
     */
    public static CompletableFuture<Void> verifyAsync() {
        if (!VERIFYING.compareAndSet(false, true)) {
            return CompletableFuture.completedFuture(null);
        }

        if (!isAuthorized()) {
            status = Status.CHECKING;
            reason = "CHECKING";
        }

        return CompletableFuture.runAsync(() -> {
            try {
                performVerification();
            } catch (Throwable t) {
                LOGGER.warn("Unexpected error during FireClient license verification", t);
                handleNetworkFailure(getCurrentUsername());
            } finally {
                VERIFYING.set(false);
            }
        }, AUTH_EXECUTOR);
    }

    private static HttpClient getHttpClient() {
        HttpClient client = httpClient;
        if (client == null) {
            client = HttpClient.newBuilder()
                    .connectTimeout(HTTP_TIMEOUT)
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .build();
            httpClient = client;
        }
        return client;
    }

    private static void performVerification() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null) {
            setLocked(Status.NETWORK_ERROR, "NETWORK_ERROR");
            return;
        }

        Session session = mc.getSession();
        if (session == null) {
            LOGGER.warn("FireClient license check aborted: MinecraftClient.getSession() returned null.");
            setLocked(Status.CRACKED_OR_INVALID, "CRACKED_OR_INVALID");
            return;
        }

        String username = session.getUsername();
        UUID profileUuid = session.getUuidOrNull();
        String accessToken = session.getAccessToken();

        currentUsername = username != null ? username : "";
        currentUuid = profileUuid != null ? normalizeUuid(profileUuid.toString()) : "";

        if (profileUuid == null) {
            LOGGER.warn("FireClient license check: session.getUuidOrNull() is null for username={}; marking CRACKED_OR_INVALID.", currentUsername);
            setLocked(Status.CRACKED_OR_INVALID, "CRACKED_OR_INVALID");
            return;
        }

        if (username == null || username.isBlank()) {
            LOGGER.warn("FireClient license check: session.getUsername() is blank for uuid={}; marking CRACKED_OR_INVALID.", currentUuid);
            setLocked(Status.CRACKED_OR_INVALID, "CRACKED_OR_INVALID");
            return;
        }

        if (accessToken == null || accessToken.isBlank() || "0".equals(accessToken)) {
            LOGGER.warn("FireClient license check: missing/offline session token for username={} (uuid={}); marking CRACKED_OR_INVALID.", username, currentUuid);
            setLocked(Status.CRACKED_OR_INVALID, "CRACKED_OR_INVALID");
            return;
        }

        MinecraftSessionService sessionService = mc.getSessionService();
        if (sessionService == null) {
            LOGGER.warn("FireClient license check: MinecraftClient.getSessionService() returned null.");
            setLocked(Status.CRACKED_OR_INVALID, "CRACKED_OR_INVALID");
            return;
        }

        // Step 2: Generate a pure hex SHA-1 serverId compatible with Mojang Session Server (no underscores or special chars)
        String serverId = generateMojangServerId();
        LOGGER.info("Starting FireClient license check for username={}, uuid={}, serverId={}", username, currentUuid, serverId);

        // Step 3: Verify account ownership directly with Mojang (accessToken NEVER leaves this Mojang call)
        try {
            sessionService.joinServer(profileUuid, accessToken, serverId);
            LOGGER.info("Mojang joinServer succeeded for username={} (serverId={})", username, serverId);
        } catch (AuthenticationUnavailableException e) {
            LOGGER.warn("Mojang joinServer failed with {}: {}", e.getClass().getSimpleName(), sanitizeMessage(e.getMessage(), accessToken));
            handleNetworkFailure(username);
            return;
        } catch (AuthenticationException e) {
            LOGGER.warn("Mojang joinServer threw {}: {}", e.getClass().getSimpleName(), sanitizeMessage(e.getMessage(), accessToken));
            if (isNetworkCause(e)) {
                handleNetworkFailure(username);
            } else {
                setLocked(Status.CRACKED_OR_INVALID, "CRACKED_OR_INVALID");
            }
            return;
        } catch (Exception e) {
            LOGGER.warn("Mojang joinServer threw unexpected {}: {}", e.getClass().getSimpleName(), sanitizeMessage(e.getMessage(), accessToken));
            if (isNetworkCause(e)) {
                handleNetworkFailure(username);
            } else {
                setLocked(Status.CRACKED_OR_INVALID, "CRACKED_OR_INVALID");
            }
            return;
        }

        // Step 4: Check whitelist on Cloudflare Worker using ONLY normalized 32-char lowercase UUID
        try {
            String normalizedUuid = profileUuid.toString().toLowerCase(Locale.ROOT).replace("-", "");
            currentUuid = normalizedUuid;
            String encodedUuid = URLEncoder.encode(normalizedUuid, StandardCharsets.UTF_8);
            URI uri = URI.create(VERIFY_ENDPOINT + "?uuid=" + encodedUuid);

            HttpRequest request = HttpRequest.newBuilder(uri)
                    .timeout(HTTP_TIMEOUT)
                    .header("Accept", "application/json")
                    .header("User-Agent", "FireClient/" + FireClient.MC_VERSION)
                    .GET()
                    .build();

            HttpResponse<String> response = getHttpClient().send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int statusCode = response.statusCode();
            String body = response.body();

            LOGGER.info("Cloudflare Worker /verify (uuid={}) responded HTTP {} | body={}",
                    normalizedUuid, statusCode, body != null ? body : "<null>");

            if (statusCode >= 500 || statusCode == 408 || statusCode == 429) {
                LOGGER.warn("License worker returned transient HTTP {}.", statusCode);
                handleNetworkFailure(username);
                return;
            }

            if (body == null || body.isBlank()) {
                handleNetworkFailure(username);
                return;
            }

            JsonElement parsed = JsonParser.parseString(body);
            if (!parsed.isJsonObject()) {
                handleNetworkFailure(username);
                return;
            }

            JsonObject obj = parsed.getAsJsonObject();
            if (!obj.has("authorized") || !obj.get("authorized").isJsonPrimitive()) {
                handleNetworkFailure(username);
                return;
            }

            boolean authorized = obj.get("authorized").getAsBoolean();
            String workerReason = (obj.has("reason") && obj.get("reason").isJsonPrimitive())
                    ? obj.get("reason").getAsString().trim()
                    : "";
            String workerUuid = (obj.has("uuid") && obj.get("uuid").isJsonPrimitive())
                    ? obj.get("uuid").getAsString().trim()
                    : "";

            if (!workerUuid.isBlank()) {
                currentUuid = normalizeUuid(workerUuid);
            }

            if (authorized) {
                ModuleGrant grant = parseModulesGrant(obj);
                allowAllModules = grant.allowAll();
                allowedModules = grant.modules();
                status = Status.AUTHORIZED;
                reason = "AUTHORIZED";
                saveVerifiedCache(username, currentUuid, grant.allowAll(), grant.modules());
                dispatchPermissionEnforcement();
                LOGGER.info("FireClient license verified online for {} (uuid={}, modules={})",
                        username, currentUuid, grant.allowAll() ? "*" : grant.modules().size());
            } else {
                Status mapped = mapWorkerReason(workerReason);
                String finalReason = workerReason.isBlank() ? mapped.name() : workerReason.toUpperCase(Locale.ROOT);
                clearCachedUsername(username);
                setLocked(mapped, finalReason);
                LOGGER.info("FireClient license denied for {} (reason={})", username, finalReason);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.warn("Cloudflare Worker /verify interrupted: {}", e.getMessage());
            handleNetworkFailure(username);
        } catch (IOException e) {
            LOGGER.warn("Cloudflare Worker /verify network error ({}): {}", e.getClass().getSimpleName(), sanitizeMessage(e.getMessage(), accessToken));
            handleNetworkFailure(username);
        } catch (Exception e) {
            LOGGER.warn("Cloudflare Worker /verify parse error ({}): {}", e.getClass().getSimpleName(), sanitizeMessage(e.getMessage(), accessToken));
            handleNetworkFailure(username);
        }
    }

    /**
     * Generates a pure lowercase hex SHA-1 serverId (0-9a-f only, no underscores or symbols)
     * matching Mojang Session Server's serverId format requirements.
     */
    private static String generateMojangServerId() {
        String seed = UUID.randomUUID().toString();
        try {
            MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
            byte[] digest = sha1.digest(seed.getBytes(StandardCharsets.UTF_8));
            return new BigInteger(1, digest).toString(16).toLowerCase(Locale.ROOT);
        } catch (NoSuchAlgorithmException e) {
            return seed.replace("-", "").toLowerCase(Locale.ROOT);
        }
    }

    private static String sanitizeMessage(String message, String accessToken) {
        if (message == null || message.isBlank()) {
            return "<no message>";
        }
        if (accessToken != null && !accessToken.isBlank() && message.contains(accessToken)) {
            return message.replace(accessToken, "[REDACTED]");
        }
        return message;
    }

    private static void handleNetworkFailure(String username) {
        ModuleGrant cachedGrant = readVerifiedOfflineCache(username);
        if (cachedGrant != null) {
            allowAllModules = cachedGrant.allowAll();
            allowedModules = cachedGrant.modules();
            status = Status.AUTHORIZED_OFFLINE_CACHE;
            reason = "AUTHORIZED_OFFLINE_CACHE";
            dispatchPermissionEnforcement();
            LOGGER.info("Network unreachable; unlocked FireClient via verified username cache for {} (modules={})",
                    username, cachedGrant.allowAll() ? "*" : cachedGrant.modules().size());
        } else {
            setLocked(Status.NETWORK_ERROR, "NETWORK_ERROR");
        }
    }

    private static void setLocked(Status newStatus, String newReason) {
        allowAllModules = false;
        allowedModules = Set.of();
        status = newStatus;
        reason = newReason != null ? newReason : newStatus.name();
        dispatchPermissionEnforcement();
    }

    private static ModuleGrant parseModulesGrant(JsonObject obj) {
        if (obj == null || !obj.has("modules") || obj.get("modules").isJsonNull() || !obj.get("modules").isJsonArray()) {
            return new ModuleGrant(true, Set.of());
        }
        JsonArray arr = obj.getAsJsonArray("modules");
        Set<String> parsed = new LinkedHashSet<>();
        for (JsonElement el : arr) {
            if (el == null || !el.isJsonPrimitive()) {
                continue;
            }
            String token = el.getAsString();
            if (token == null) {
                continue;
            }
            String clean = token.trim().toLowerCase(Locale.ROOT);
            if (clean.isEmpty()) {
                continue;
            }
            if ("*".equals(clean)) {
                return new ModuleGrant(true, Set.of());
            }
            parsed.add(clean);
        }
        return new ModuleGrant(false, Set.copyOf(parsed));
    }

    private static void dispatchPermissionEnforcement() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null) {
            return;
        }
        mc.execute(() -> {
            FireClient fc = FireClient.getInstance();
            if (fc != null && fc.getModuleManager() != null) {
                fc.getModuleManager().enforceModulePermissions(mc);
            }
            if (mc.currentScreen instanceof CrosshairEditorScreen && !isModuleAllowed("crosshair")) {
                mc.setScreen(new FireClientScreen(null));
            } else if (mc.currentScreen instanceof AutoLoginScreen && !isModuleAllowed("auto_login")) {
                mc.setScreen(new FireClientScreen(null));
            }
        });
    }

    private record ModuleGrant(boolean allowAll, Set<String> modules) {
    }

    private static Status mapWorkerReason(String rawReason) {
        if (rawReason == null || rawReason.isBlank()) {
            return Status.NOT_WHITELISTED;
        }
        String upper = rawReason.trim().toUpperCase(Locale.ROOT);
        if (upper.contains("CRACK") || upper.contains("INVALID") || upper.contains("AUTH") || upper.contains("JOIN")) {
            return Status.CRACKED_OR_INVALID;
        }
        if (upper.contains("EXPIRE")) {
            return Status.EXPIRED;
        }
        if (upper.contains("NETWORK") || upper.contains("TIMEOUT")) {
            return Status.NETWORK_ERROR;
        }
        return Status.NOT_WHITELISTED;
    }

    private static boolean isNetworkCause(Throwable throwable) {
        Throwable cursor = throwable;
        int depth = 0;
        while (cursor != null && depth < 8) {
            if (cursor instanceof IOException || cursor instanceof AuthenticationUnavailableException) {
                return true;
            }
            cursor = cursor.getCause();
            depth++;
        }
        return false;
    }

    private static String normalizeUuid(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replace("-", "").trim().toLowerCase(Locale.ROOT);
    }

    private static Path getCachePath() {
        try {
            return FabricLoader.getInstance().getConfigDir().resolve("fireclient_license.json");
        } catch (Throwable t) {
            return null;
        }
    }

    private static synchronized ModuleGrant readVerifiedOfflineCache(String username) {
        if (username == null || username.isBlank()) {
            return null;
        }
        Path path = getCachePath();
        if (path == null || !Files.exists(path)) {
            return null;
        }
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonElement parsed = JsonParser.parseReader(reader);
            if (!parsed.isJsonObject()) {
                return null;
            }
            JsonObject root = parsed.getAsJsonObject();
            String key = username.trim().toLowerCase(Locale.ROOT);
            if (root.has("verifiedUsers") && root.get("verifiedUsers").isJsonObject()) {
                JsonObject users = root.getAsJsonObject("verifiedUsers");
                if (users.has(key) && users.get(key).isJsonObject()) {
                    return parseModulesGrant(users.getAsJsonObject(key));
                }
            }
            if (root.has("verifiedUsername") && root.get("verifiedUsername").isJsonPrimitive()
                    && key.equals(root.get("verifiedUsername").getAsString().trim().toLowerCase(Locale.ROOT))) {
                return new ModuleGrant(true, Set.of());
            }
        } catch (Exception e) {
            LOGGER.warn("Could not read FireClient license cache.");
        }
        return null;
    }

    private static synchronized void saveVerifiedCache(String username, String uuid, boolean allowAll, Set<String> modules) {
        if (username == null || username.isBlank()) {
            return;
        }
        Path path = getCachePath();
        if (path == null) {
            return;
        }
        try {
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            JsonObject root = readCacheRoot(path);
            JsonObject users = (root.has("verifiedUsers") && root.get("verifiedUsers").isJsonObject())
                    ? root.getAsJsonObject("verifiedUsers")
                    : new JsonObject();

            String key = username.trim().toLowerCase(Locale.ROOT);
            JsonObject entry = new JsonObject();
            entry.addProperty("username", username.trim());
            entry.addProperty("uuid", normalizeUuid(uuid));
            entry.addProperty("verifiedAt", System.currentTimeMillis());
            JsonArray modArr = new JsonArray();
            if (allowAll) {
                modArr.add("*");
            } else if (modules != null) {
                for (String modId : modules) {
                    if (modId != null && !modId.isBlank()) {
                        modArr.add(modId.toLowerCase(Locale.ROOT));
                    }
                }
            }
            entry.add("modules", modArr);

            users.add(key, entry);
            root.add("verifiedUsers", users);
            root.addProperty("verifiedUsername", username.trim());

            try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(root, writer);
            }
        } catch (Exception e) {
            LOGGER.warn("Could not save FireClient license cache.");
        }
    }

    private static synchronized void clearCachedUsername(String username) {
        if (username == null || username.isBlank()) {
            return;
        }
        Path path = getCachePath();
        if (path == null || !Files.exists(path)) {
            return;
        }
        try {
            JsonObject root = readCacheRoot(path);
            String key = username.trim().toLowerCase(Locale.ROOT);
            boolean modified = false;

            if (root.has("verifiedUsers") && root.get("verifiedUsers").isJsonObject()) {
                JsonObject users = root.getAsJsonObject("verifiedUsers");
                if (users.has(key)) {
                    users.remove(key);
                    modified = true;
                }
            }
            if (root.has("verifiedUsername") && root.get("verifiedUsername").isJsonPrimitive()
                    && key.equals(root.get("verifiedUsername").getAsString().trim().toLowerCase(Locale.ROOT))) {
                root.remove("verifiedUsername");
                modified = true;
            }
            if (modified) {
                try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                    GSON.toJson(root, writer);
                }
            }
        } catch (Exception e) {
            LOGGER.warn("Could not update FireClient license cache.");
        }
    }

    private static JsonObject readCacheRoot(Path path) {
        if (!Files.exists(path)) {
            return new JsonObject();
        }
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonElement parsed = JsonParser.parseReader(reader);
            if (parsed.isJsonObject()) {
                return parsed.getAsJsonObject();
            }
        } catch (Exception ignored) {
        }
        return new JsonObject();
    }
}
