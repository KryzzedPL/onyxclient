package com.onyxclient.config;

import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public class OnyxConfig {

    private static final Path CONFIG_FILE = FabricLoader.getInstance()
        .getConfigDir().resolve("onyxclient.json");

    public Map<String, int[]>   positions = new HashMap<>();
    public Map<String, Boolean> enabled   = new HashMap<>();
    public Map<String, String>  colors    = new HashMap<>();
    public Map<String, String>  bgColors  = new HashMap<>();
    public Map<String, Float>   scales    = new HashMap<>();

    // Global
    public boolean rainbowMode  = false;
    public String  accentColor  = "#7c3aed";

    // Crosshair
    public String  crosshairStyle = "default"; // default, dot, circle, cross, arrow
    public String  crosshairColor = "#ffffff";
    public int     crosshairSize  = 5;

    // Custom sky
    public boolean customSky      = false;
    public String  skyColor       = "#1a1a2e";
    public String  fogColor       = "#0d0d1a";

    // Chunk borders
    public boolean chunkBorders   = false;

    // Light level
    public boolean lightLevel     = false;

    // Death coords
    public List<String> deathCoords = new ArrayList<>();

    // Minimap
    public boolean minimapEnabled = false;
    public int     minimapSize    = 80;
    public int[]   minimapPos     = {10, 10};

    // Chat filter
    public List<String> chatFilters = new ArrayList<>();

    public static OnyxConfig load() {
        if (!Files.exists(CONFIG_FILE)) {
            OnyxConfig cfg = new OnyxConfig();
            cfg.setDefaults();
            cfg.save();
            return cfg;
        }
        try (Reader r = Files.newBufferedReader(CONFIG_FILE)) {
            OnyxConfig cfg = new Gson().fromJson(r, OnyxConfig.class);
            if (cfg == null) cfg = new OnyxConfig();
            cfg.setDefaults();
            return cfg;
        } catch (Exception e) {
            OnyxConfig cfg = new OnyxConfig();
            cfg.setDefaults();
            return cfg;
        }
    }

    public void save() {
        try {
            Files.createDirectories(CONFIG_FILE.getParent());
            try (Writer w = Files.newBufferedWriter(CONFIG_FILE)) {
                new GsonBuilder().setPrettyPrinting().create().toJson(this, w);
            }
        } catch (Exception e) {
            System.err.println("[OnyxClient] Config save: " + e.getMessage());
        }
    }

    private void setDefaults() {
        // HUD positions
        positions.putIfAbsent("fps",       new int[]{4, 4});
        positions.putIfAbsent("ping",      new int[]{4, 16});
        positions.putIfAbsent("coords",    new int[]{4, 28});
        positions.putIfAbsent("armor",     new int[]{4, 40});
        positions.putIfAbsent("speed",     new int[]{4, 52});
        positions.putIfAbsent("direction", new int[]{4, 64});
        positions.putIfAbsent("cps",       new int[]{4, 76});
        positions.putIfAbsent("time",      new int[]{4, 88});
        positions.putIfAbsent("tps",       new int[]{4, 100});
        positions.putIfAbsent("reach",     new int[]{4, 112});
        positions.putIfAbsent("combo",     new int[]{200, 100});
        positions.putIfAbsent("kills",     new int[]{4, 124});
        positions.putIfAbsent("potions",   new int[]{4, 136});
        positions.putIfAbsent("deathcoord",new int[]{4, 148});

        // Enabled
        enabled.putIfAbsent("fps",        true);
        enabled.putIfAbsent("ping",       true);
        enabled.putIfAbsent("coords",     true);
        enabled.putIfAbsent("armor",      false);
        enabled.putIfAbsent("speed",      false);
        enabled.putIfAbsent("direction",  false);
        enabled.putIfAbsent("cps",        false);
        enabled.putIfAbsent("time",       false);
        enabled.putIfAbsent("tps",        false);
        enabled.putIfAbsent("reach",      false);
        enabled.putIfAbsent("combo",      false);
        enabled.putIfAbsent("kills",      false);
        enabled.putIfAbsent("potions",    false);
        enabled.putIfAbsent("deathcoord", false);
        // Render
        enabled.putIfAbsent("fullbright", false);
        enabled.putIfAbsent("nofog",      false);
        enabled.putIfAbsent("zoom",       false);
        enabled.putIfAbsent("freelook",   false);
        enabled.putIfAbsent("hitboxes",   false);
        enabled.putIfAbsent("nametags",   false);
        enabled.putIfAbsent("chams",      false);
        enabled.putIfAbsent("esp",        false);
        enabled.putIfAbsent("tracers",    false);
        enabled.putIfAbsent("fastplace",  false);
        enabled.putIfAbsent("hitparticles",false);
        enabled.putIfAbsent("blockHit",   false);
        // Misc
        enabled.putIfAbsent("noHurtCam",  false);
        enabled.putIfAbsent("noPumpkin",  false);
        enabled.putIfAbsent("betterChat", false);
        enabled.putIfAbsent("timeChanger",false);
        enabled.putIfAbsent("weatherChanger",false);
        enabled.putIfAbsent("chatFilter", false);

        // Colors
        colors.putIfAbsent("fps",        "#ffffff");
        colors.putIfAbsent("ping",       "#4ade80");
        colors.putIfAbsent("coords",     "#a78bfa");
        colors.putIfAbsent("armor",      "#f59e0b");
        colors.putIfAbsent("speed",      "#60a5fa");
        colors.putIfAbsent("direction",  "#f472b6");
        colors.putIfAbsent("cps",        "#34d399");
        colors.putIfAbsent("time",       "#94a3b8");
        colors.putIfAbsent("tps",        "#4ade80");
        colors.putIfAbsent("reach",      "#fbbf24");
        colors.putIfAbsent("combo",      "#f472b6");
        colors.putIfAbsent("kills",      "#f87171");
        colors.putIfAbsent("potions",    "#c4b5fd");
        colors.putIfAbsent("deathcoord", "#f87171");

        // BG colors
        String transparent = "#00000000";
        for (String key : new String[]{"fps","ping","coords","armor","speed","direction","cps","time","tps","reach","combo","kills","potions","deathcoord"}) {
            bgColors.putIfAbsent(key, transparent);
        }

        // Scales
        for (String key : new String[]{"fps","ping","coords","armor","speed","direction","cps","time","tps","reach","combo","kills","potions","deathcoord"}) {
            scales.putIfAbsent(key, 1.0f);
        }

        if (deathCoords == null) deathCoords = new ArrayList<>();
        if (chatFilters  == null) chatFilters  = new ArrayList<>();
        if (minimapPos   == null) minimapPos   = new int[]{10, 10};
    }

    public boolean isEnabled(String id) { return enabled.getOrDefault(id, false); }
    public int[]   getPos(String id)    { return positions.getOrDefault(id, new int[]{4, 4}); }
    public int     getColor(String id)  { return hexToArgb(colors.getOrDefault(id, "#ffffff")); }
    public int     getBgColor(String id){ return hexToArgb(bgColors.getOrDefault(id, "#00000000")); }
    public float   getScale(String id)  { return scales.getOrDefault(id, 1.0f); }

    public static int hexToArgb(String hex) {
        try {
            hex = hex.replace("#", "");
            if (hex.length() == 6) hex = "ff" + hex;
            return (int) Long.parseLong(hex, 16);
        } catch (Exception e) { return 0xffffffff; }
    }

    public static String argbToHex(int argb) {
        return String.format("#%08x", argb);
    }
}
