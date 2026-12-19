package com.fireclient.waypoints;

import com.fireclient.autologin.AutoLoginStorage;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Persists user waypoints and automatic death points to config/fireclient/waypoints.json,
 * strictly isolated by World/Server key and Dimension (overworld, the_nether, the_end).
 */
public final class WaypointStorage {

    private static final Logger LOGGER = LoggerFactory.getLogger("FireClient-Waypoints");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final int MAX_DEATH_POINTS_PER_CONTEXT = 10;

    public static final int[] PRESET_COLORS = new int[]{
            0xFF5555, // Flame Red
            0xFF8C2E, // Molten Orange
            0xFFD447, // Gold
            0x55FF66, // Emerald Green
            0x45E6FF, // Cyan
            0x5C94FF, // Sky Blue
            0xC77DFF, // Amethyst Purple
            0xFFFFFF  // Pure White
    };

    public static final class Waypoint {
        private final String id;
        private String name;
        private int x;
        private int y;
        private int z;
        private final String worldKey;
        private final String dimension;
        private int colorRgb;
        private boolean visible;
        private final boolean deathPoint;
        private final long createdAt;

        public Waypoint(
                String id,
                String name,
                int x,
                int y,
                int z,
                String worldKey,
                String dimension,
                int colorRgb,
                boolean visible,
                boolean deathPoint,
                long createdAt
        ) {
            this.id = (id != null && !id.isBlank()) ? id : UUID.randomUUID().toString();
            this.name = (name != null && !name.isBlank()) ? name.trim() : "Waypoint";
            this.x = x;
            this.y = y;
            this.z = z;
            this.worldKey = normalizeKey(worldKey);
            this.dimension = normalizeDimension(dimension);
            this.colorRgb = colorRgb & 0x00FFFFFF;
            this.visible = visible;
            this.deathPoint = deathPoint;
            this.createdAt = createdAt > 0L ? createdAt : System.currentTimeMillis();
        }

        public String getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            if (name != null && !name.isBlank()) {
                this.name = name.trim();
            }
        }

        public int getX() {
            return x;
        }

        public int getY() {
            return y;
        }

        public int getZ() {
            return z;
        }

        public void setCoords(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public String getWorldKey() {
            return worldKey;
        }

        public String getDimension() {
            return dimension;
        }

        public int getColorRgb() {
            return colorRgb;
        }

        public int getColorArgb() {
            return 0xFF000000 | (colorRgb & 0x00FFFFFF);
        }

        public void setColorRgb(int colorRgb) {
            this.colorRgb = colorRgb & 0x00FFFFFF;
        }

        public boolean isVisible() {
            return visible;
        }

        public void setVisible(boolean visible) {
            this.visible = visible;
        }

        public void toggleVisible() {
            this.visible = !this.visible;
        }

        public boolean isDeathPoint() {
            return deathPoint;
        }

        public long getCreatedAt() {
            return createdAt;
        }
    }

    private final Path storagePath;
    private final List<Waypoint> waypoints = new ArrayList<>();
    private boolean loaded = false;

    public WaypointStorage() {
        this.storagePath = FabricLoader.getInstance()
                .getConfigDir()
                .resolve("fireclient")
                .resolve("waypoints.json");
    }

    public Path getStoragePath() {
        return storagePath;
    }

    public synchronized void ensureLoaded() {
        if (!loaded) {
            load();
        }
    }

    public synchronized void load() {
        waypoints.clear();
        loaded = true;
        if (!Files.exists(storagePath)) {
            return;
        }
        try (BufferedReader reader = Files.newBufferedReader(storagePath, StandardCharsets.UTF_8)) {
            JsonElement parsed = JsonParser.parseReader(reader);
            if (!parsed.isJsonObject()) {
                return;
            }
            JsonObject root = parsed.getAsJsonObject();
            if (!root.has("waypoints") || !root.get("waypoints").isJsonArray()) {
                return;
            }
            JsonArray arr = root.getAsJsonArray("waypoints");
            for (JsonElement el : arr) {
                if (!el.isJsonObject()) {
                    continue;
                }
                JsonObject obj = el.getAsJsonObject();
                String id = obj.has("id") ? obj.get("id").getAsString() : UUID.randomUUID().toString();
                String name = obj.has("name") ? obj.get("name").getAsString() : "Waypoint";
                int x = obj.has("x") ? obj.get("x").getAsInt() : 0;
                int y = obj.has("y") ? obj.get("y").getAsInt() : 64;
                int z = obj.has("z") ? obj.get("z").getAsInt() : 0;
                String worldKey = obj.has("worldKey") ? obj.get("worldKey").getAsString() : "default";
                String dimension = obj.has("dimension") ? obj.get("dimension").getAsString() : "overworld";
                int colorRgb = obj.has("colorRgb") ? obj.get("colorRgb").getAsInt() : PRESET_COLORS[1];
                boolean visible = !obj.has("visible") || obj.get("visible").getAsBoolean();
                boolean deathPoint = obj.has("deathPoint") && obj.get("deathPoint").getAsBoolean();
                long createdAt = obj.has("createdAt") ? obj.get("createdAt").getAsLong() : System.currentTimeMillis();
                waypoints.add(new Waypoint(id, name, x, y, z, worldKey, dimension, colorRgb, visible, deathPoint, createdAt));
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load waypoints from {}", storagePath, e);
        }
    }

    public synchronized void save() {
        try {
            Path parent = storagePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            JsonObject root = new JsonObject();
            root.addProperty("version", 1);
            JsonArray arr = new JsonArray();
            for (Waypoint wp : waypoints) {
                JsonObject obj = new JsonObject();
                obj.addProperty("id", wp.getId());
                obj.addProperty("name", wp.getName());
                obj.addProperty("x", wp.getX());
                obj.addProperty("y", wp.getY());
                obj.addProperty("z", wp.getZ());
                obj.addProperty("worldKey", wp.getWorldKey());
                obj.addProperty("dimension", wp.getDimension());
                obj.addProperty("colorRgb", wp.getColorRgb());
                obj.addProperty("visible", wp.isVisible());
                obj.addProperty("deathPoint", wp.isDeathPoint());
                obj.addProperty("createdAt", wp.getCreatedAt());
                arr.add(obj);
            }
            root.add("waypoints", arr);
            try (BufferedWriter writer = Files.newBufferedWriter(storagePath, StandardCharsets.UTF_8)) {
                GSON.toJson(root, writer);
            }
        } catch (Exception e) {
            LOGGER.error("Failed to save waypoints to {}", storagePath, e);
        }
    }

    public synchronized List<Waypoint> getForContext(String worldKey, @Nullable String dimension) {
        ensureLoaded();
        String normWorld = normalizeKey(worldKey);
        String normDim = dimension != null ? normalizeDimension(dimension) : null;
        List<Waypoint> result = new ArrayList<>();
        for (Waypoint wp : waypoints) {
            if (!wp.getWorldKey().equals(normWorld)) {
                continue;
            }
            if (normDim != null && !wp.getDimension().equals(normDim)) {
                continue;
            }
            result.add(wp);
        }
        return result;
    }

    public synchronized List<Waypoint> getAll() {
        ensureLoaded();
        return Collections.unmodifiableList(new ArrayList<>(waypoints));
    }

    public synchronized int getTotalCount() {
        ensureLoaded();
        return waypoints.size();
    }

    public synchronized Waypoint addWaypoint(
            String name,
            int x,
            int y,
            int z,
            String worldKey,
            String dimension,
            int colorRgb,
            boolean deathPoint
    ) {
        ensureLoaded();
        Waypoint wp = new Waypoint(
                UUID.randomUUID().toString(),
                name,
                x,
                y,
                z,
                worldKey,
                dimension,
                colorRgb,
                true,
                deathPoint,
                System.currentTimeMillis()
        );
        waypoints.add(0, wp);
        if (deathPoint) {
            pruneOldDeathPoints(wp.getWorldKey(), wp.getDimension());
        }
        save();
        return wp;
    }

    public synchronized boolean updateWaypoint(String id, String name, int x, int y, int z, int colorRgb) {
        ensureLoaded();
        for (Waypoint wp : waypoints) {
            if (wp.getId().equals(id)) {
                wp.setName(name);
                wp.setCoords(x, y, z);
                wp.setColorRgb(colorRgb);
                save();
                return true;
            }
        }
        return false;
    }

    public synchronized boolean toggleVisibility(String id) {
        ensureLoaded();
        for (Waypoint wp : waypoints) {
            if (wp.getId().equals(id)) {
                wp.toggleVisible();
                save();
                return true;
            }
        }
        return false;
    }

    public synchronized boolean deleteWaypoint(String id) {
        ensureLoaded();
        boolean removed = waypoints.removeIf(wp -> wp.getId().equals(id));
        if (removed) {
            save();
        }
        return removed;
    }

    private void pruneOldDeathPoints(String worldKey, String dimension) {
        int count = 0;
        for (int i = 0; i < waypoints.size(); i++) {
            Waypoint wp = waypoints.get(i);
            if (wp.isDeathPoint() && wp.getWorldKey().equals(worldKey) && wp.getDimension().equals(dimension)) {
                count++;
                if (count > MAX_DEATH_POINTS_PER_CONTEXT) {
                    waypoints.remove(i);
                    i--;
                }
            }
        }
    }

    public static String resolveCurrentWorldKey(@Nullable MinecraftClient client) {
        if (client == null) {
            return "default";
        }
        if (client.isInSingleplayer() && client.getServer() != null) {
            String levelName = client.getServer().getSaveProperties() != null
                    ? client.getServer().getSaveProperties().getLevelName()
                    : "singleplayer";
            return "sp:" + normalizeKey(levelName);
        }
        ServerInfo server = client.getCurrentServerEntry();
        if (server != null && server.address != null && !server.address.isBlank()) {
            return "mp:" + AutoLoginStorage.normalizeServerAddress(server.address);
        }
        return "local";
    }

    public static String resolveCurrentDimension(@Nullable MinecraftClient client) {
        if (client == null || client.world == null || client.world.getRegistryKey() == null) {
            return "overworld";
        }
        return normalizeDimension(client.world.getRegistryKey().getValue().getPath());
    }

    public static String normalizeKey(@Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return "default";
        }
        return raw.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", "_");
    }

    public static String normalizeDimension(@Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return "overworld";
        }
        String lower = raw.trim().toLowerCase(Locale.ROOT);
        int colon = lower.indexOf(':');
        return colon >= 0 ? lower.substring(colon + 1) : lower;
    }
}
