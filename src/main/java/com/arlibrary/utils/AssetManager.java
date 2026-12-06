package com.arlibrary.utils;

import javafx.scene.image.Image;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Generates and caches procedural JavaFX textures and reusable {@link PhongMaterial}
 * instances using pure Java pixel generation so 3D meshes share GPU resources efficiently.
 */
public final class AssetManager {

    private final Map<String, Image> textureCache = new HashMap<>();
    private final Map<String, PhongMaterial> materialCache = new HashMap<>();

    public PhongMaterial getOakWoodMaterial() {
        return materialCache.computeIfAbsent("oak_wood", key -> {
            Image grain = getOrCreateWoodTexture("oak_grain",
                    Color.rgb(168, 122, 76), Color.rgb(138, 94, 52), 42L);
            PhongMaterial mat = new PhongMaterial();
            mat.setDiffuseMap(grain);
            mat.setSpecularColor(Color.rgb(110, 90, 70));
            mat.setSpecularPower(22.0);
            return mat;
        });
    }

    public PhongMaterial getFloorWoodMaterial() {
        return materialCache.computeIfAbsent("floor_wood", key -> {
            Image parquet = getOrCreateParquetTexture("floor_parquet", 256, 256);
            PhongMaterial mat = new PhongMaterial();
            mat.setDiffuseMap(parquet);
            mat.setSpecularColor(Color.rgb(135, 115, 92));
            mat.setSpecularPower(36.0);
            return mat;
        });
    }

    public PhongMaterial getMahoganyMaterial() {
        return materialCache.computeIfAbsent("mahogany_wood", key -> {
            Image grain = getOrCreateWoodTexture("mahogany_grain",
                    Color.rgb(92, 46, 32), Color.rgb(62, 28, 18), 99L);
            PhongMaterial mat = new PhongMaterial();
            mat.setDiffuseMap(grain);
            mat.setSpecularColor(Color.rgb(120, 95, 80));
            mat.setSpecularPower(28.0);
            return mat;
        });
    }

    public PhongMaterial getWallPlasterMaterial() {
        return materialCache.computeIfAbsent("wall_plaster", key -> {
            Image plaster = getOrCreatePlasterTexture("wall_plaster_tex",
                    Color.rgb(236, 229, 214), Color.rgb(224, 216, 200));
            PhongMaterial mat = new PhongMaterial();
            mat.setDiffuseMap(plaster);
            mat.setSpecularColor(Color.rgb(40, 40, 40));
            mat.setSpecularPower(8.0);
            return mat;
        });
    }

    public PhongMaterial getCeilingMaterial() {
        return materialCache.computeIfAbsent("ceiling_plaster", key -> {
            PhongMaterial mat = new PhongMaterial(Color.rgb(242, 238, 228));
            mat.setSpecularColor(Color.rgb(30, 30, 30));
            mat.setSpecularPower(6.0);
            return mat;
        });
    }

    public PhongMaterial getRugMaterial() {
        return materialCache.computeIfAbsent("reading_rug", key -> {
            Image rugTex = getOrCreateRugTexture("reading_rug_tex", 256, 256);
            PhongMaterial mat = new PhongMaterial();
            mat.setDiffuseMap(rugTex);
            mat.setSpecularColor(Color.rgb(20, 20, 20));
            mat.setSpecularPower(4.0);
            return mat;
        });
    }

    public PhongMaterial getBrassMaterial() {
        return materialCache.computeIfAbsent("polished_brass", key -> {
            PhongMaterial mat = new PhongMaterial(Color.rgb(198, 162, 82));
            mat.setSpecularColor(Color.rgb(255, 240, 190));
            mat.setSpecularPower(64.0);
            return mat;
        });
    }

    public PhongMaterial getWindowGlassMaterial() {
        return materialCache.computeIfAbsent("window_glass", key -> {
            PhongMaterial mat = new PhongMaterial(Color.rgb(185, 222, 248, 0.42));
            mat.setSpecularColor(Color.rgb(240, 250, 255));
            mat.setSpecularPower(90.0);
            return mat;
        });
    }

    public PhongMaterial getWindowSkyMaterial(boolean nightMode) {
        String key = nightMode ? "window_sky_night" : "window_sky_day";
        return materialCache.computeIfAbsent(key, k -> {
            PhongMaterial mat = new PhongMaterial(
                    nightMode ? Color.rgb(22, 32, 62) : Color.rgb(208, 232, 255)
            );
            mat.setSelfIlluminationMap(getOrCreateSolidImage(
                    key + "_glow",
                    nightMode ? Color.rgb(36, 52, 92) : Color.rgb(215, 238, 255)
            ));
            return mat;
        });
    }

    public PhongMaterial getLampGlowMaterial(boolean enabled) {
        String key = enabled ? "lamp_glow_on" : "lamp_glow_off";
        return materialCache.computeIfAbsent(key, k -> {
            PhongMaterial mat = new PhongMaterial(
                    enabled ? Color.rgb(255, 240, 195) : Color.rgb(160, 155, 145)
            );
            if (enabled) {
                mat.setSelfIlluminationMap(getOrCreateSolidImage("lamp_self_illum", Color.rgb(255, 232, 165)));
            }
            return mat;
        });
    }

    public PhongMaterial getPaperEdgeMaterial() {
        return materialCache.computeIfAbsent("paper_edge", key -> {
            PhongMaterial mat = new PhongMaterial(Color.rgb(242, 236, 220));
            mat.setSpecularColor(Color.rgb(50, 50, 45));
            mat.setSpecularPower(6.0);
            return mat;
        });
    }

    public PhongMaterial getBookSpineMaterial(int paletteIndex) {
        int normalized = Math.floorMod(paletteIndex, BOOK_PALETTE.length);
        return materialCache.computeIfAbsent("book_palette_" + normalized, key -> {
            Color base = BOOK_PALETTE[normalized];
            PhongMaterial mat = new PhongMaterial(base);
            mat.setSpecularColor(Color.rgb(165, 150, 130));
            mat.setSpecularPower(20.0);
            return mat;
        });
    }

    public PhongMaterial getFoliageMaterial() {
        return materialCache.computeIfAbsent("plant_foliage", key -> {
            PhongMaterial mat = new PhongMaterial(Color.rgb(54, 108, 62));
            mat.setSpecularColor(Color.rgb(80, 120, 80));
            mat.setSpecularPower(12.0);
            return mat;
        });
    }

    public PhongMaterial getCeramicMaterial() {
        return materialCache.computeIfAbsent("ceramic_pot", key -> {
            PhongMaterial mat = new PhongMaterial(Color.rgb(176, 104, 72));
            mat.setSpecularColor(Color.rgb(210, 180, 160));
            mat.setSpecularPower(32.0);
            return mat;
        });
    }

    public int getCachedMaterialCount() {
        return materialCache.size();
    }

    public int getCachedTextureCount() {
        return textureCache.size();
    }

    private Image getOrCreateWoodTexture(String key, Color light, Color dark, long seed) {
        return textureCache.computeIfAbsent(key, k -> {
            int width = 128;
            int height = 128;
            WritableImage image = new WritableImage(width, height);
            PixelWriter writer = image.getPixelWriter();
            Random random = new Random(seed);

            for (int y = 0; y < height; y++) {
                double streakNoise = (random.nextDouble() - 0.5) * 0.14;
                for (int x = 0; x < width; x++) {
                    double wave = 0.5 + 0.5 * Math.sin(x * 0.14 + Math.sin(y * 0.08) * 2.2);
                    double grain = Math.max(0.0, Math.min(1.0, wave * 0.72 + streakNoise + (random.nextDouble() - 0.5) * 0.06));
                    writer.setColor(x, y, light.interpolate(dark, grain));
                }
            }
            return image;
        });
    }

    private Image getOrCreateParquetTexture(String key, int width, int height) {
        return textureCache.computeIfAbsent(key, k -> {
            WritableImage image = new WritableImage(width, height);
            PixelWriter writer = image.getPixelWriter();
            Color warmOak = Color.rgb(164, 118, 72);
            Color richOak = Color.rgb(128, 86, 48);
            Color seamColor = Color.rgb(74, 48, 28);

            int plankWidth = 64;
            int plankHeight = 32;
            for (int y = 0; y < height; y++) {
                int row = y / plankHeight;
                int offset = (row % 2) * (plankWidth / 2);
                for (int x = 0; x < width; x++) {
                    int shiftedX = (x + offset) % width;
                    boolean seam = (y % plankHeight == 0) || (shiftedX % plankWidth == 0);
                    if (seam) {
                        writer.setColor(x, y, seamColor);
                    } else {
                        int plankId = row * 7 + (shiftedX / plankWidth) * 13;
                        double toneBias = ((plankId % 5) / 4.0) * 0.35;
                        double grain = 0.5 + 0.5 * Math.sin((y % plankHeight) * 0.45 + Math.sin(shiftedX * 0.12) * 1.8);
                        double t = Math.max(0.0, Math.min(1.0, grain * 0.55 + toneBias));
                        writer.setColor(x, y, warmOak.interpolate(richOak, t));
                    }
                }
            }
            return image;
        });
    }

    private Image getOrCreatePlasterTexture(String key, Color c1, Color c2) {
        return textureCache.computeIfAbsent(key, k -> {
            int size = 128;
            WritableImage image = new WritableImage(size, size);
            PixelWriter writer = image.getPixelWriter();
            Random random = new Random(71L);
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    double t = 0.35 + random.nextDouble() * 0.3;
                    writer.setColor(x, y, c1.interpolate(c2, t));
                }
            }
            return image;
        });
    }

    private Image getOrCreateRugTexture(String key, int width, int height) {
        return textureCache.computeIfAbsent(key, k -> {
            WritableImage image = new WritableImage(width, height);
            PixelWriter writer = image.getPixelWriter();
            Color crimson = Color.rgb(122, 38, 42);
            Color navyBorder = Color.rgb(34, 48, 76);
            Color goldTrim = Color.rgb(198, 162, 92);

            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int edgeDist = Math.min(Math.min(x, width - 1 - x), Math.min(y, height - 1 - y));
                    if (edgeDist < 12) {
                        writer.setColor(x, y, navyBorder);
                    } else if (edgeDist < 18 || (edgeDist >= 32 && edgeDist < 36)) {
                        writer.setColor(x, y, goldTrim);
                    } else {
                        boolean weave = ((x / 4 + y / 4) % 2 == 0);
                        writer.setColor(x, y, weave ? crimson : crimson.darker());
                    }
                }
            }
            return image;
        });
    }

    private Image getOrCreateSolidImage(String key, Color color) {
        return textureCache.computeIfAbsent(key, k -> {
            WritableImage image = new WritableImage(4, 4);
            PixelWriter writer = image.getPixelWriter();
            for (int y = 0; y < 4; y++) {
                for (int x = 0; x < 4; x++) {
                    writer.setColor(x, y, color);
                }
            }
            return image;
        });
    }

    private static final Color[] BOOK_PALETTE = {
            Color.rgb(138, 42, 40),   // Crimson cloth
            Color.rgb(38, 72, 114),   // Navy cloth
            Color.rgb(42, 94, 62),    // Forest green
            Color.rgb(162, 110, 44),  // Ochre leather
            Color.rgb(92, 54, 40),    // Espresso leather
            Color.rgb(104, 52, 96),   // Plum cloth
            Color.rgb(58, 92, 98),    // Slate teal
            Color.rgb(154, 72, 48),   // Terracotta
            Color.rgb(66, 68, 76),    // Charcoal linen
            Color.rgb(184, 146, 78)   // Antique gold
    };
}
