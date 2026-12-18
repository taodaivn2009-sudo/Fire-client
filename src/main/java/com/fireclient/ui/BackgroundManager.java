package com.fireclient.ui;

import com.fireclient.FireClient;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Android/Zalith-safe Custom Title & Menu Background Manager for FireClient (Minecraft 1.21.4).
 *
 * - Never invokes JFileChooser, AWT file dialogs, or TinyFileDialogs.
 * - Automatically creates and scans config/fireclient/backgrounds/ for .png (native) and .jpg/.jpeg (safe conversion).
 * - Registers NativeImageBackedTexture safely on the Render Thread and always destroys/closes old textures to prevent leaks.
 * - Renders images with true aspect-ratio Center-Crop (Cover) scaling plus a configurable 0%-80% dim overlay.
 */
public final class BackgroundManager {

    public static final String DEFAULT_ID = "default";

    private static final Logger LOGGER = LoggerFactory.getLogger("FireClient-Backgrounds");

    private final Path backgroundsDir;
    private final List<String> availableFiles = new ArrayList<>();

    private String selectedBackground = DEFAULT_ID;
    private float dimOpacity = 0.35f; // 0.0f .. 0.80f
    private boolean applyToMenuScreen = true;

    private Identifier activeTextureId = null;
    private NativeImageBackedTexture activeTexture = null;
    private int imageWidth = 0;
    private int imageHeight = 0;
    private int textureSequence = 0;
    private boolean dirty = true;

    public BackgroundManager() {
        this.backgroundsDir = FabricLoader.getInstance()
                .getConfigDir()
                .resolve("fireclient")
                .resolve("backgrounds");
        ensureDirectoryExists();
        scanDirectory();
    }

    public Path getBackgroundsDir() {
        return backgroundsDir;
    }

    public String getDisplayFolderPath() {
        return "config/fireclient/backgrounds/";
    }

    public void ensureDirectoryExists() {
        try {
            Files.createDirectories(backgroundsDir);
        } catch (Exception e) {
            LOGGER.warn("Could not create FireClient backgrounds directory at {}", backgroundsDir, e);
        }
    }

    public synchronized List<String> getAvailableBackgrounds() {
        return Collections.unmodifiableList(new ArrayList<>(availableFiles));
    }

    public String getSelectedBackground() {
        return selectedBackground;
    }

    public boolean isDefaultSelected() {
        return selectedBackground == null || selectedBackground.isBlank() || DEFAULT_ID.equalsIgnoreCase(selectedBackground);
    }

    public float getDimOpacity() {
        return dimOpacity;
    }

    public int getDimPercent() {
        return Math.round(dimOpacity * 100.0f);
    }

    public boolean isApplyToMenuScreen() {
        return applyToMenuScreen;
    }

    public void setSelectedBackground(String fileName) {
        setSelectedBackgroundSilent(fileName);
        saveConfig();
    }

    public void setSelectedBackgroundSilent(String fileName) {
        String sanitized = sanitizeFileName(fileName);
        if (sanitized.isEmpty() || DEFAULT_ID.equalsIgnoreCase(sanitized)) {
            this.selectedBackground = DEFAULT_ID;
        } else {
            this.selectedBackground = sanitized;
        }
        this.dirty = true;
    }

    public void setDimOpacity(float opacity) {
        setDimOpacitySilent(opacity);
        saveConfig();
    }

    public void setDimOpacitySilent(float opacity) {
        if (Float.isNaN(opacity) || Float.isInfinite(opacity)) {
            this.dimOpacity = 0.35f;
            return;
        }
        float clamped = Math.max(0.0f, Math.min(0.80f, opacity));
        this.dimOpacity = Math.round(clamped * 100.0f) / 100.0f;
    }

    public void setApplyToMenuScreen(boolean apply) {
        this.applyToMenuScreen = apply;
        saveConfig();
    }

    public void setApplyToMenuScreenSilent(boolean apply) {
        this.applyToMenuScreen = apply;
    }

    /**
     * Rescans config/fireclient/backgrounds/ and marks the active texture for immediate reload.
     */
    public synchronized void reloadBackgrounds() {
        ensureDirectoryExists();
        scanDirectory();
        if (!isDefaultSelected() && !containsIgnoreCase(availableFiles, selectedBackground)) {
            selectedBackground = DEFAULT_ID;
        }
        this.dirty = true;
        if (RenderSystem.isOnRenderThread()) {
            ensureTextureLoadedOnRenderThread();
        }
    }

    private synchronized void scanDirectory() {
        availableFiles.clear();
        if (!Files.isDirectory(backgroundsDir)) {
            return;
        }
        try (Stream<Path> stream = Files.list(backgroundsDir)) {
            stream.filter(Files::isRegularFile)
                    .map(p -> p.getFileName().toString())
                    .filter(BackgroundManager::isSupportedImageFile)
                    .sorted(Comparator.comparing(s -> s.toLowerCase(Locale.ROOT)))
                    .forEach(availableFiles::add);
        } catch (Exception e) {
            LOGGER.warn("Failed to scan FireClient backgrounds folder: {}", backgroundsDir, e);
        }
    }

    private static boolean isSupportedImageFile(String name) {
        if (name == null || name.isBlank() || name.startsWith(".")) {
            return false;
        }
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg");
    }

    private static String sanitizeFileName(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty() || trimmed.contains("..") || trimmed.contains("/") || trimmed.contains("\\")) {
            return "";
        }
        return trimmed;
    }

    private static boolean containsIgnoreCase(List<String> list, String target) {
        if (target == null) {
            return false;
        }
        for (String item : list) {
            if (item.equalsIgnoreCase(target)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Renders the selected custom background with true aspect-ratio Center-Crop (Cover) scaling
     * and applies the configured Dim Overlay (plus optional extra dim for overlay menus).
     *
     * @return true if a custom image background was rendered, false if caller should draw the Default backdrop.
     */
    public boolean renderCustomBackground(DrawContext context, int screenWidth, int screenHeight, float extraDim) {
        if (context == null || screenWidth <= 0 || screenHeight <= 0) {
            return false;
        }
        if (dirty) {
            ensureTextureLoadedOnRenderThread();
        }
        if (activeTextureId == null || imageWidth <= 0 || imageHeight <= 0) {
            return false;
        }

        double screenAspect = (double) screenWidth / (double) screenHeight;
        double imgAspect = (double) imageWidth / (double) imageHeight;

        int regionW;
        int regionH;
        float u;
        float v;

        if (imgAspect > screenAspect) {
            // Image is wider than viewport: crop left and right edges evenly
            regionH = imageHeight;
            regionW = Math.max(1, Math.min(imageWidth, (int) Math.round(imageHeight * screenAspect)));
            u = (imageWidth - regionW) / 2.0f;
            v = 0.0f;
        } else {
            // Image is taller than viewport: crop top and bottom edges evenly
            regionW = imageWidth;
            regionH = Math.max(1, Math.min(imageHeight, (int) Math.round(imageWidth / screenAspect)));
            u = 0.0f;
            v = (imageHeight - regionH) / 2.0f;
        }

        context.drawTexture(
                RenderLayer::getGuiTextured,
                activeTextureId,
                0,
                0,
                u,
                v,
                screenWidth,
                screenHeight,
                regionW,
                regionH,
                imageWidth,
                imageHeight
        );

        float totalDim = Math.max(0.0f, Math.min(0.92f, dimOpacity + Math.max(0.0f, extraDim)));
        int dimAlpha = Math.round(totalDim * 255.0f);
        if (dimAlpha > 0) {
            context.fill(0, 0, screenWidth, screenHeight, (dimAlpha << 24));
        }
        return true;
    }

    private void ensureTextureLoadedOnRenderThread() {
        if (!RenderSystem.isOnRenderThread()) {
            return;
        }
        this.dirty = false;
        destroyActiveTexture();

        if (isDefaultSelected()) {
            return;
        }

        String fileName = sanitizeFileName(selectedBackground);
        if (fileName.isEmpty()) {
            selectedBackground = DEFAULT_ID;
            return;
        }

        Path imagePath = backgroundsDir.resolve(fileName).normalize();
        if (!imagePath.startsWith(backgroundsDir.normalize()) || !Files.isRegularFile(imagePath)) {
            LOGGER.warn("Selected background '{}' not found in {}", fileName, backgroundsDir);
            selectedBackground = DEFAULT_ID;
            return;
        }

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.getTextureManager() == null) {
            this.dirty = true;
            return;
        }

        NativeImage nativeImage = null;
        try {
            nativeImage = readImageSafely(imagePath);
            if (nativeImage == null || nativeImage.getWidth() <= 0 || nativeImage.getHeight() <= 0) {
                if (nativeImage != null) {
                    nativeImage.close();
                }
                return;
            }

            int w = nativeImage.getWidth();
            int h = nativeImage.getHeight();
            NativeImageBackedTexture backed = new NativeImageBackedTexture(nativeImage);
            nativeImage = null; // Ownership transferred to NativeImageBackedTexture

            textureSequence++;
            Identifier texId = Identifier.of(FireClient.MOD_ID, "dynamic/custom_bg_" + textureSequence);
            mc.getTextureManager().registerTexture(texId, backed);

            this.activeTextureId = texId;
            this.activeTexture = backed;
            this.imageWidth = w;
            this.imageHeight = h;
            LOGGER.info("Loaded custom FireClient background '{}' ({}x{})", fileName, w, h);
        } catch (Throwable t) {
            if (nativeImage != null) {
                try {
                    nativeImage.close();
                } catch (Throwable ignored) {
                }
            }
            LOGGER.warn("Failed to load custom background '{}': {}", fileName, t.getMessage());
        }
    }

    /**
     * Reads .png directly via Minecraft's NativeImage (100% Android/Zalith compatible).
     * For .jpg/.jpeg, attempts a safe in-memory PNG transcode via javax.imageio wrapped in Throwable guard.
     */
    private static NativeImage readImageSafely(Path path) throws IOException {
        String lower = path.getFileName().toString().toLowerCase(Locale.ROOT);
        if (lower.endsWith(".png")) {
            try (InputStream in = Files.newInputStream(path)) {
                return NativeImage.read(in);
            }
        }
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            try (InputStream in = Files.newInputStream(path)) {
                java.awt.image.BufferedImage buffered = javax.imageio.ImageIO.read(in);
                if (buffered == null) {
                    LOGGER.warn("JPEG decoder returned null for {}", path.getFileName());
                    return null;
                }
                ByteArrayOutputStream pngOut = new ByteArrayOutputStream();
                boolean written = javax.imageio.ImageIO.write(buffered, "png", pngOut);
                if (!written) {
                    LOGGER.warn("Could not convert JPEG '{}' to PNG buffer", path.getFileName());
                    return null;
                }
                try (ByteArrayInputStream pngIn = new ByteArrayInputStream(pngOut.toByteArray())) {
                    return NativeImage.read(pngIn);
                }
            } catch (Throwable t) {
                LOGGER.warn("JPEG conversion unavailable on this runtime for '{}' (use .png for full Android compatibility): {}",
                        path.getFileName(), t.getMessage());
                return null;
            }
        }
        return null;
    }

    public void destroyActiveTexture() {
        Identifier oldId = this.activeTextureId;
        NativeImageBackedTexture oldTex = this.activeTexture;
        this.activeTextureId = null;
        this.activeTexture = null;
        this.imageWidth = 0;
        this.imageHeight = 0;

        if (oldId != null) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc != null && mc.getTextureManager() != null) {
                TextureManager tm = mc.getTextureManager();
                try {
                    tm.destroyTexture(oldId);
                } catch (Throwable ignored) {
                }
            }
        }
        if (oldTex != null) {
            try {
                oldTex.close();
            } catch (Throwable ignored) {
            }
        }
    }

    public void shutdown() {
        if (RenderSystem.isOnRenderThread()) {
            destroyActiveTexture();
        }
    }

    private void saveConfig() {
        FireClient fc = FireClient.getInstance();
        if (fc != null) {
            fc.saveConfig();
        }
    }
}
