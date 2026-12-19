package com.fireclient.module.impl;

import com.fireclient.input.Keybind;
import com.fireclient.module.HudModule;
import com.fireclient.module.ModuleCategory;
import com.fireclient.module.ModuleIcon;
import com.fireclient.setting.BooleanSetting;
import com.fireclient.setting.ColorSetting;
import com.fireclient.setting.ModeSetting;
import com.fireclient.ui.FireTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Draggable Coordinates HUD displaying live X, Y, Z coordinates, cardinal direction (N/S/E/W),
 * optional Nether/Overworld linked coordinates, and customizable format & colors.
 */
public final class CoordinatesModule extends HudModule {

    public static final String FORMAT_MULTILINE = "multiline";
    public static final String FORMAT_INLINE = "inline";
    public static final String FORMAT_COMPACT = "compact";

    private final ModeSetting format;
    private final BooleanSetting showDirection;
    private final BooleanSetting showDimensionConvert;
    private final ColorSetting textColor;

    public CoordinatesModule() {
        super(
                "coordinates",
                "fireclient.module.coordinates.name",
                "fireclient.module.coordinates.desc",
                ModuleCategory.SURVIVAL,
                ModuleIcon.COORDS,
                Keybind.none(),
                true,
                0.015,
                0.76
        );

        this.format = addSetting(new ModeSetting(
                "format",
                "fireclient.setting.coords.format",
                "fireclient.setting.coords.format",
                FORMAT_MULTILINE,
                FORMAT_MULTILINE,
                FORMAT_INLINE,
                FORMAT_COMPACT
        ));
        this.showDirection = addSetting(new BooleanSetting(
                "show_direction",
                "fireclient.setting.coords.direction",
                true
        ));
        this.showDimensionConvert = addSetting(new BooleanSetting(
                "show_dimension_convert",
                "fireclient.setting.coords.nether_coords",
                false
        ));
        this.textColor = addSetting(new ColorSetting(
                "text_color",
                "fireclient.setting.coords.text_color",
                255, 255, 255, 255
        ));
    }

    private List<String> buildLines(MinecraftClient client, boolean editing) {
        int x = 128;
        int y = 64;
        int z = -256;
        Direction facing = Direction.NORTH;
        boolean inNether = false;
        boolean inOverworld = true;

        if (client != null && client.player != null) {
            x = client.player.getBlockX();
            y = client.player.getBlockY();
            z = client.player.getBlockZ();
            facing = client.player.getHorizontalFacing();
            if (client.world != null) {
                inNether = client.world.getRegistryKey() == World.NETHER;
                inOverworld = client.world.getRegistryKey() == World.OVERWORLD;
            }
        }

        String dirShort = switch (facing) {
            case NORTH -> "N (-Z)";
            case SOUTH -> "S (+Z)";
            case EAST -> "E (+X)";
            case WEST -> "W (-X)";
            default -> "N";
        };
        String dirMini = switch (facing) {
            case NORTH -> "N";
            case SOUTH -> "S";
            case EAST -> "E";
            case WEST -> "W";
            default -> "N";
        };

        List<String> lines = new ArrayList<>(4);
        String mode = format.getValue();
        if (FORMAT_INLINE.equals(mode)) {
            String base = "XYZ: " + x + ", " + y + ", " + z;
            if (showDirection.isEnabled()) {
                base += " [" + dirMini + "]";
            }
            lines.add(base);
        } else if (FORMAT_COMPACT.equals(mode)) {
            String base = x + " / " + y + " / " + z;
            if (showDirection.isEnabled()) {
                base += " " + dirMini;
            }
            lines.add(base);
        } else {
            lines.add("X: " + x + (showDirection.isEnabled() ? "   " + dirShort : ""));
            lines.add("Y: " + y);
            lines.add("Z: " + z);
        }

        if (showDimensionConvert.isEnabled() && (inOverworld || inNether || editing)) {
            if (inNether) {
                lines.add("OW: " + (x * 8) + ", " + (z * 8));
            } else {
                lines.add("Nether: " + Math.floorDiv(x, 8) + ", " + Math.floorDiv(z, 8));
            }
        }
        return lines;
    }

    @Override
    public int getBaseWidth(MinecraftClient client) {
        List<String> lines = buildLines(client, true);
        int maxW = 72;
        if (client != null && client.textRenderer != null) {
            for (String line : lines) {
                maxW = Math.max(maxW, client.textRenderer.getWidth(line));
            }
        }
        return maxW + 14;
    }

    @Override
    public int getBaseHeight(MinecraftClient client) {
        List<String> lines = buildLines(client, true);
        return lines.size() * 11 + 8;
    }

    @Override
    protected void renderContent(DrawContext context, MinecraftClient client, boolean editing) {
        if (client == null) {
            return;
        }
        List<String> lines = buildLines(client, editing);
        int w = getBaseWidth(client);
        int h = lines.size() * 11 + 8;
        if (isShowBackground()) {
            FireTheme.drawPanel(context, 0, 0, w, h, FireTheme.hudBg(), FireTheme.hudBorder());
        }
        int col = resolveHudTextColor(textColor);
        for (int i = 0; i < lines.size(); i++) {
            context.drawTextWithShadow(client.textRenderer, lines.get(i), 7, 5 + i * 11, col);
        }
    }
}
