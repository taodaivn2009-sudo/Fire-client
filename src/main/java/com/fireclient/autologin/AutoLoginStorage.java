package com.fireclient.autologin;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.Session;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Local AES-256-GCM encrypted credential vault for FireClient AutoLogin.
 *
 * - Stored separately at config/fireclient/autologin.dat (never inside config/fireclient.json).
 * - Key derived via PBKDF2WithHmacSHA256 from the current Minecraft account UUID + FireClient
 *   internal salt + per-file random salt, encrypted with a fresh 12-byte random IV on every save.
 * - Entries are indexed by normalized "serverAddress|username" (lowercase, trimmed, no whitespace,
 *   trailing ":25565" removed).
 * - Passwords and login commands are NEVER logged to any logger or stdout/stderr.
 */
public final class AutoLoginStorage {

    public static final String DEFAULT_COMMAND = "login";

    private static final Logger LOGGER = LoggerFactory.getLogger("FireClient-AutoLogin");
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private static final byte[] MAGIC = new byte[]{'F', 'C', 'A', 'L'};
    private static final byte FORMAT_VERSION = 1;
    private static final int FILE_SALT_BYTES = 16;
    private static final int GCM_IV_BYTES = 12;
    private static final int GCM_TAG_BITS = 128;
    private static final int PBKDF2_ITERATIONS = 65_536;
    private static final int AES_KEY_BITS = 256;

    // Internal application salt combined with the active Minecraft account UUID for local key derivation
    private static final String INTERNAL_SALT = "FireClient::AutoLogin::AES256GCM::1.21.4::VaultSalt";

    private final Path storagePath;
    private final Map<String, AutoLoginEntry> entries = new LinkedHashMap<>();
    private String loadedIdentity = null;

    public AutoLoginStorage() {
        this.storagePath = FabricLoader.getInstance()
                .getConfigDir()
                .resolve("fireclient")
                .resolve("autologin.dat");
    }

    public static final class AutoLoginEntry {
        private final String serverAddress;
        private final String username;
        private final String command;
        private final String password;
        private final boolean autoSend;

        public AutoLoginEntry(
                String serverAddress,
                String username,
                String command,
                String password,
                boolean autoSend
        ) {
            this.serverAddress = normalizeServerAddress(serverAddress);
            this.username = normalizeUsername(username);
            this.command = sanitizeCommand(command);
            this.password = sanitizePassword(password);
            this.autoSend = autoSend;
        }

        public String getKey() {
            return buildKey(serverAddress, username);
        }

        public String getServerAddress() {
            return serverAddress;
        }

        public String getUsername() {
            return username;
        }

        public String getCommand() {
            return command;
        }

        public String getPassword() {
            return password;
        }

        public boolean isAutoSend() {
            return autoSend;
        }

        public AutoLoginEntry withAutoSend(boolean enabled) {
            return new AutoLoginEntry(serverAddress, username, command, password, enabled);
        }
    }

    /**
     * Normalizes a Minecraft server address: trims, removes whitespace, lowercases, and strips ":25565".
     */
    public static String normalizeServerAddress(@Nullable String raw) {
        if (raw == null) {
            return "";
        }
        String cleaned = raw.trim().replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
        while (cleaned.endsWith(".")) {
            cleaned = cleaned.substring(0, cleaned.length() - 1);
        }
        if (cleaned.endsWith(":25565")) {
            cleaned = cleaned.substring(0, cleaned.length() - 6);
        }
        return cleaned;
    }

    /**
     * Normalizes a Minecraft username: trims, removes whitespace, lowercases.
     */
    public static String normalizeUsername(@Nullable String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
    }

    /**
     * Sanitizes a custom login command: removes leading slashes, control characters, and trims whitespace.
     * Falls back to "login" if empty.
     */
    public static String sanitizeCommand(@Nullable String raw) {
        if (raw == null) {
            return DEFAULT_COMMAND;
        }
        String cleaned = raw.replace("\r", "").replace("\n", "").trim();
        while (cleaned.startsWith("/")) {
            cleaned = cleaned.substring(1).trim();
        }
        // Keep only the command token(s) without control chars
        cleaned = cleaned.replaceAll("\\p{Cntrl}", "").trim();
        return cleaned.isEmpty() ? DEFAULT_COMMAND : cleaned;
    }

    /**
     * Sanitizes a password by stripping line breaks / control characters that could inject extra chat lines.
     */
    public static String sanitizePassword(@Nullable String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replace("\r", "").replace("\n", "").replaceAll("\\p{Cntrl}", "");
    }

    public static String buildKey(@Nullable String serverAddress, @Nullable String username) {
        return normalizeServerAddress(serverAddress) + "|" + normalizeUsername(username);
    }

    public static String getCurrentAccountUsername() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.getSession() != null) {
            String name = mc.getSession().getUsername();
            if (name != null && !name.isBlank()) {
                return normalizeUsername(name);
            }
        }
        return "player";
    }

    private static String getCurrentKeyIdentity() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.getSession() != null) {
            Session session = mc.getSession();
            UUID uuid = session.getUuidOrNull();
            if (uuid != null) {
                return uuid.toString().toLowerCase(Locale.ROOT).replace("-", "");
            }
            String username = session.getUsername();
            if (username != null && !username.isBlank()) {
                return "name:" + normalizeUsername(username);
            }
        }
        return "fireclient-local-default";
    }

    private static SecretKey deriveKey(String identity, byte[] fileSalt) throws Exception {
        char[] material = (identity + "|" + INTERNAL_SALT).toCharArray();
        PBEKeySpec spec = new PBEKeySpec(material, fileSalt, PBKDF2_ITERATIONS, AES_KEY_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] encoded = factory.generateSecret(spec).getEncoded();
            try {
                return new SecretKeySpec(encoded, "AES");
            } finally {
                Arrays.fill(encoded, (byte) 0);
            }
        } finally {
            spec.clearPassword();
            Arrays.fill(material, '\0');
        }
    }

    private synchronized void ensureLoaded() {
        String currentIdentity = getCurrentKeyIdentity();
        if (currentIdentity.equals(loadedIdentity)) {
            return;
        }
        loadedIdentity = currentIdentity;
        entries.clear();

        if (!Files.exists(storagePath)) {
            return;
        }

        try {
            byte[] rawBytes = Files.readAllBytes(storagePath);
            int headerLen = MAGIC.length + 1 + FILE_SALT_BYTES + GCM_IV_BYTES;
            if (rawBytes.length <= headerLen + 16) {
                LOGGER.warn("AutoLogin vault file is empty or invalid; starting with an empty list.");
                return;
            }
            for (int i = 0; i < MAGIC.length; i++) {
                if (rawBytes[i] != MAGIC[i]) {
                    LOGGER.warn("AutoLogin vault header mismatch; ignoring unreadable file.");
                    return;
                }
            }
            byte version = rawBytes[MAGIC.length];
            if (version != FORMAT_VERSION) {
                LOGGER.warn("Unsupported AutoLogin vault version {}; ignoring file.", version);
                return;
            }

            int offset = MAGIC.length + 1;
            byte[] fileSalt = Arrays.copyOfRange(rawBytes, offset, offset + FILE_SALT_BYTES);
            offset += FILE_SALT_BYTES;
            byte[] iv = Arrays.copyOfRange(rawBytes, offset, offset + GCM_IV_BYTES);
            offset += GCM_IV_BYTES;
            byte[] cipherText = Arrays.copyOfRange(rawBytes, offset, rawBytes.length);

            SecretKey key = deriveKey(currentIdentity, fileSalt);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] plainBytes = cipher.doFinal(cipherText);
            try {
                String json = new String(plainBytes, StandardCharsets.UTF_8);
                parseJson(json);
            } finally {
                Arrays.fill(plainBytes, (byte) 0);
            }
        } catch (Exception e) {
            // Never log credentials, decrypted bytes, or cipher payloads
            LOGGER.warn("Could not decrypt AutoLogin vault for the current account ({}).", e.getClass().getSimpleName());
        }
    }

    private void parseJson(String json) {
        JsonElement rootEl = JsonParser.parseString(json);
        if (!rootEl.isJsonObject()) {
            return;
        }
        JsonObject root = rootEl.getAsJsonObject();
        if (!root.has("entries") || !root.get("entries").isJsonArray()) {
            return;
        }
        JsonArray arr = root.getAsJsonArray("entries");
        for (JsonElement el : arr) {
            if (!el.isJsonObject()) {
                continue;
            }
            JsonObject obj = el.getAsJsonObject();
            String server = obj.has("server") && obj.get("server").isJsonPrimitive()
                    ? obj.get("server").getAsString() : "";
            String user = obj.has("username") && obj.get("username").isJsonPrimitive()
                    ? obj.get("username").getAsString() : "";
            String cmd = obj.has("command") && obj.get("command").isJsonPrimitive()
                    ? obj.get("command").getAsString() : DEFAULT_COMMAND;
            String pwd = obj.has("password") && obj.get("password").isJsonPrimitive()
                    ? obj.get("password").getAsString() : "";
            boolean autoSend = !obj.has("autoSend") || !obj.get("autoSend").isJsonPrimitive()
                    || obj.get("autoSend").getAsBoolean();

            AutoLoginEntry entry = new AutoLoginEntry(server, user, cmd, pwd, autoSend);
            if (!entry.getServerAddress().isEmpty() && !entry.getUsername().isEmpty() && !entry.getPassword().isEmpty()) {
                entries.put(entry.getKey(), entry);
            }
        }
    }

    public synchronized void save() {
        ensureLoaded();
        String currentIdentity = getCurrentKeyIdentity();

        try {
            if (storagePath.getParent() != null) {
                Files.createDirectories(storagePath.getParent());
            }

            JsonObject root = new JsonObject();
            root.addProperty("version", 1);
            JsonArray arr = new JsonArray();
            for (AutoLoginEntry entry : entries.values()) {
                JsonObject obj = new JsonObject();
                obj.addProperty("server", entry.getServerAddress());
                obj.addProperty("username", entry.getUsername());
                obj.addProperty("command", entry.getCommand());
                obj.addProperty("password", entry.getPassword());
                obj.addProperty("autoSend", entry.isAutoSend());
                arr.add(obj);
            }
            root.add("entries", arr);

            byte[] plainBytes = GSON.toJson(root).getBytes(StandardCharsets.UTF_8);
            byte[] fileSalt = new byte[FILE_SALT_BYTES];
            byte[] iv = new byte[GCM_IV_BYTES];
            SECURE_RANDOM.nextBytes(fileSalt);
            SECURE_RANDOM.nextBytes(iv);

            byte[] cipherText;
            try {
                SecretKey key = deriveKey(currentIdentity, fileSalt);
                Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
                cipherText = cipher.doFinal(plainBytes);
            } finally {
                Arrays.fill(plainBytes, (byte) 0);
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream(MAGIC.length + 1 + FILE_SALT_BYTES + GCM_IV_BYTES + cipherText.length);
            out.write(MAGIC);
            out.write(FORMAT_VERSION);
            out.write(fileSalt);
            out.write(iv);
            out.write(cipherText);
            byte[] payload = out.toByteArray();

            Path tmpPath = storagePath.resolveSibling("autologin.dat.tmp");
            Files.write(tmpPath, payload);
            try {
                Files.move(tmpPath, storagePath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(tmpPath, storagePath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {
            LOGGER.warn("Could not save AutoLogin vault ({}).", e.getClass().getSimpleName());
        }
    }

    public synchronized @Nullable AutoLoginEntry getEntry(String serverAddress, String username) {
        ensureLoaded();
        String key = buildKey(serverAddress, username);
        return entries.get(key);
    }

    public synchronized @Nullable AutoLoginEntry getByKey(String key) {
        ensureLoaded();
        if (key == null) {
            return null;
        }
        return entries.get(key);
    }

    public synchronized List<AutoLoginEntry> getAllEntries() {
        ensureLoaded();
        return Collections.unmodifiableList(new ArrayList<>(entries.values()));
    }

    public synchronized List<AutoLoginEntry> getEntriesForCurrentAccount() {
        ensureLoaded();
        String user = getCurrentAccountUsername();
        List<AutoLoginEntry> list = new ArrayList<>();
        for (AutoLoginEntry entry : entries.values()) {
            if (entry.getUsername().equalsIgnoreCase(user)) {
                list.add(entry);
            }
        }
        return list;
    }

    public synchronized boolean putEntry(
            @Nullable String previousKey,
            String serverAddress,
            String username,
            String command,
            String password,
            boolean autoSend
    ) {
        ensureLoaded();
        AutoLoginEntry entry = new AutoLoginEntry(serverAddress, username, command, password, autoSend);
        if (entry.getServerAddress().isEmpty() || entry.getUsername().isEmpty() || entry.getPassword().isEmpty()) {
            return false;
        }
        if (previousKey != null && !previousKey.isEmpty() && !previousKey.equals(entry.getKey())) {
            entries.remove(previousKey);
        }
        entries.put(entry.getKey(), entry);
        save();
        return true;
    }

    public synchronized boolean toggleAutoSend(String key) {
        ensureLoaded();
        AutoLoginEntry existing = entries.get(key);
        if (existing == null) {
            return false;
        }
        AutoLoginEntry updated = existing.withAutoSend(!existing.isAutoSend());
        entries.put(key, updated);
        save();
        return true;
    }

    public synchronized boolean removeEntry(String key) {
        ensureLoaded();
        if (key == null || entries.remove(key) == null) {
            return false;
        }
        save();
        return true;
    }

    public synchronized int getEntryCount() {
        ensureLoaded();
        return entries.size();
    }
}
