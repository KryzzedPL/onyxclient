package com.onyxclient.hud;

import com.onyxclient.OnyxClientMod;
import com.onyxclient.config.OnyxConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.util.math.MathHelper;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;

public class HudManager {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    // ── CPS ──────────────────────────────────────────────────────────────────
    // Śledzi wszystkie kliknięcia LPM (nie tylko przy entity)
    private final java.util.ArrayDeque<Long> clickTimestamps = new java.util.ArrayDeque<>();
    private int displayCps = 0;

    // ── Combo ─────────────────────────────────────────────────────────────────
    private int combo = 0;
    private long lastHit = 0;
    private static final long COMBO_TIMEOUT = 3000;

    // ── Kill counter ──────────────────────────────────────────────────────────
    private int kills = 0;

    // ── TPS estimation ────────────────────────────────────────────────────────
    private long lastTickTime = System.currentTimeMillis();
    private double estimatedTps = 20.0;

    // ── Emote notification ────────────────────────────────────────────────────
    private String activeEmote = null;
    private long emoteStart = 0;
    private static final long EMOTE_DURATION = 3000; // 3 sekundy

    private static final String[] EMOTE_NAMES = {
        "Machanie", "Taniec", "Uścisk", "Flex",
        "Oklaski", "Świętowanie", "Spanie", "Salut"
    };
    private static final String[] EMOTE_ICONS = {
        "👋", "🕺", "🤝", "💪", "🙌", "🎉", "😴", "🫡"
    };

    // ── API ───────────────────────────────────────────────────────────────────

    /**
     * Wywoływane przy każdym kliknięciu LPM (z mixin lub InputHandler).
     * Rejestruje timestamp kliknięcia do obliczenia CPS w oknie 1s.
     */
    public void onLeftClick() {
        clickTimestamps.addLast(System.currentTimeMillis());
    }

    public void onKill()      { kills++; }
    public void onHitEntity() { combo++; lastHit = System.currentTimeMillis(); }

    /**
     * Odtwarza emotkę — pokazuje nakładkę na HUD przez EMOTE_DURATION ms.
     */
    public void playEmote(int index) {
        if (index < 0 || index >= EMOTE_NAMES.length) return;
        activeEmote = EMOTE_ICONS[index] + "  " + EMOTE_NAMES[index];
        emoteStart  = System.currentTimeMillis();
        // Wyślij komendę na serwer jeśli jest odpowiedni plugin (opcjonalnie)
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null && mc.getNetworkHandler() != null) {
            // np. mc.player.networkHandler.sendChatCommand("emote " + EMOTE_NAMES[index]);
        }
    }

    public void tick() {
        long now = System.currentTimeMillis();

        // CPS: zlicz kliknięcia z ostatniej sekundy
        while (!clickTimestamps.isEmpty() && now - clickTimestamps.peekFirst() > 1000) {
            clickTimestamps.pollFirst();
        }
        displayCps = clickTimestamps.size();

        // Combo timeout
        if (combo > 0 && now - lastHit > COMBO_TIMEOUT) combo = 0;

        // TPS — czas między tickami (20 TPS = 50ms/tick)
        long delta = now - lastTickTime;
        lastTickTime = now;
        estimatedTps = Math.min(20.0, 1000.0 / Math.max(1, delta));
    }

    // ─── RENDER ───────────────────────────────────────────────────────────────

    public void render(DrawContext ctx, float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;

        OnyxConfig cfg = OnyxClientMod.config;
        ClientPlayerEntity player = mc.player;
        long now = System.currentTimeMillis();
        float rainbow = (now % 3000) / 3000f;

        // ── FPS ──────────────────────────────────────────────────────────────
        if (cfg.isEnabled("fps")) {
            int fps = mc.getCurrentFps();
            int color = cfg.rainbowMode ? rainbowColor(rainbow)
                : (fps >= 120 ? 0xff4ade80 : fps >= 60 ? 0xfffbbf24 : 0xfff87171);
            renderEl(ctx, mc, "fps", "FPS: " + fps, color, cfg);
        }

        // ── PING ─────────────────────────────────────────────────────────────
        if (cfg.isEnabled("ping")) {
            int ping = getPing(mc);
            int color = cfg.rainbowMode ? rainbowColor(rainbow + 0.1f)
                : (ping < 50 ? 0xff4ade80 : ping < 100 ? 0xfffbbf24 : 0xfff87171);
            renderEl(ctx, mc, "ping", "Ping: " + ping + "ms", color, cfg);
        }

        // ── COORDS ───────────────────────────────────────────────────────────
        if (cfg.isEnabled("coords")) {
            int x = MathHelper.floor(player.getX());
            int y = MathHelper.floor(player.getY());
            int z = MathHelper.floor(player.getZ());
            renderEl(ctx, mc, "coords", "XYZ: " + x + " / " + y + " / " + z,
                cfg.rainbowMode ? rainbowColor(rainbow + 0.2f) : cfg.getColor("coords"), cfg);
        }

        // ── ARMOR ────────────────────────────────────────────────────────────
        // getArmor() zwraca punkty (0-20). Wyświetlamy jako punkty i wizualne "segmenty"
        if (cfg.isEnabled("armor")) {
            int armorPoints = player.getArmor(); // 0-20
            int fullIcons   = armorPoints / 2;
            int halfIcon    = armorPoints % 2;
            // Kolor zależny od ilości pancerza
            int color = cfg.rainbowMode ? rainbowColor(rainbow + 0.3f)
                : (armorPoints >= 16 ? 0xff4ade80 : armorPoints >= 8 ? 0xfffbbf24 : 0xfff87171);
            renderEl(ctx, mc, "armor",
                "Pancerz: " + armorPoints + "/20 (" + fullIcons + (halfIcon == 1 ? ".5" : "") + "♦)",
                color, cfg);
        }

        // ── SPEED ────────────────────────────────────────────────────────────
        if (cfg.isEnabled("speed")) {
            double vx = player.getVelocity().x, vz = player.getVelocity().z;
            double speed = Math.sqrt(vx * vx + vz * vz) * 20;
            renderEl(ctx, mc, "speed", String.format("Prędkość: %.1f b/s", speed),
                cfg.rainbowMode ? rainbowColor(rainbow + 0.4f) : cfg.getColor("speed"), cfg);
        }

        // ── DIRECTION ────────────────────────────────────────────────────────
        if (cfg.isEnabled("direction")) {
            float yaw = ((player.getYaw() % 360) + 360) % 360;
            renderEl(ctx, mc, "direction", "Kier: " + yawToDir(yaw) + " (" + (int)yaw + "°)",
                cfg.rainbowMode ? rainbowColor(rainbow + 0.5f) : cfg.getColor("direction"), cfg);
        }

        // ── CPS ──────────────────────────────────────────────────────────────
        if (cfg.isEnabled("cps")) {
            int color = cfg.rainbowMode ? rainbowColor(rainbow + 0.6f)
                : (displayCps >= 12 ? 0xff4ade80 : displayCps >= 6 ? 0xfffbbf24 : cfg.getColor("cps"));
            renderEl(ctx, mc, "cps", "CPS: " + displayCps, color, cfg);
        }

        // ── TIME ─────────────────────────────────────────────────────────────
        if (cfg.isEnabled("time")) {
            renderEl(ctx, mc, "time", "Czas: " + LocalTime.now().format(TIME_FMT),
                cfg.rainbowMode ? rainbowColor(rainbow + 0.7f) : cfg.getColor("time"), cfg);
        }

        // ── TPS ──────────────────────────────────────────────────────────────
        if (cfg.isEnabled("tps")) {
            int tpsColor = estimatedTps >= 19 ? 0xff4ade80 : estimatedTps >= 15 ? 0xfffbbf24 : 0xfff87171;
            renderEl(ctx, mc, "tps", String.format("TPS: %.1f", estimatedTps),
                cfg.rainbowMode ? rainbowColor(rainbow + 0.8f) : tpsColor, cfg);
        }

        // ── REACH ────────────────────────────────────────────────────────────
        if (cfg.isEnabled("reach")) {
            double reach = player.isCreative() ? 5.0 : 3.0;
            renderEl(ctx, mc, "reach", String.format("Zasięg: %.1f", reach),
                cfg.rainbowMode ? rainbowColor(rainbow + 0.9f) : cfg.getColor("reach"), cfg);
        }

        // ── COMBO ────────────────────────────────────────────────────────────
        if (cfg.isEnabled("combo") && combo > 1) {
            int[] pos = cfg.getPos("combo");
            float scale = cfg.getScale("combo") * (1f + combo * 0.05f);
            scale = Math.min(scale, 2.5f);
            int comboColor = cfg.rainbowMode ? rainbowColor(rainbow) : cfg.getColor("combo");
            ctx.getMatrices().push();
            ctx.getMatrices().scale(scale, scale, 1f);
            ctx.drawTextWithShadow(mc.textRenderer, combo + "x COMBO!",
                (int)(pos[0] / scale), (int)(pos[1] / scale), comboColor);
            ctx.getMatrices().pop();
        }

        // ── KILLS ────────────────────────────────────────────────────────────
        if (cfg.isEnabled("kills")) {
            renderEl(ctx, mc, "kills", "Kills: " + kills,
                cfg.rainbowMode ? rainbowColor(rainbow) : cfg.getColor("kills"), cfg);
        }

        // ── POTION EFFECTS ───────────────────────────────────────────────────
        if (cfg.isEnabled("potions")) {
            Collection<StatusEffectInstance> effects = player.getStatusEffects();
            if (!effects.isEmpty()) {
                int[] pos = cfg.getPos("potions");
                int py = pos[1];
                for (StatusEffectInstance eff : effects) {
                    int dur = eff.getDuration() / 20;
                    String name = eff.getEffectType().value().getName().getString();
                    int amp = eff.getAmplifier() + 1;
                    String text = name + " " + amp + " (" + (dur >= 60 ? dur/60 + "m" : dur + "s") + ")";
                    ctx.drawTextWithShadow(mc.textRenderer, text, pos[0], py,
                        cfg.rainbowMode ? rainbowColor(rainbow) : cfg.getColor("potions"));
                    py += 10;
                }
            }
        }

        // ── DEATH COORDS ─────────────────────────────────────────────────────
        if (cfg.isEnabled("deathcoord") && !cfg.deathCoords.isEmpty()) {
            String last = cfg.deathCoords.get(cfg.deathCoords.size() - 1);
            renderEl(ctx, mc, "deathcoord", "☠ " + last,
                cfg.rainbowMode ? rainbowColor(rainbow) : cfg.getColor("deathcoord"), cfg);
        }

        // ── CROSSHAIR ────────────────────────────────────────────────────────
        if (!cfg.crosshairStyle.equals("default")) {
            renderCrosshair(ctx, mc, cfg);
        }

        // ── MINIMAP ──────────────────────────────────────────────────────────
        if (cfg.minimapEnabled) {
            renderMinimap(ctx, mc, cfg);
        }

        // ── EMOTE NOTIFICATION ───────────────────────────────────────────────
        if (activeEmote != null) {
            long elapsed = now - emoteStart;
            if (elapsed < EMOTE_DURATION) {
                renderEmoteNotification(ctx, mc, elapsed);
            } else {
                activeEmote = null;
            }
        }
    }

    // ─── EMOTE NOTIFICATION ───────────────────────────────────────────────────

    private void renderEmoteNotification(DrawContext ctx, MinecraftClient mc, long elapsed) {
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();

        // Animacja — fade in (0-300ms), pełna widoczność, fade out (ostatnie 600ms)
        float alpha;
        if (elapsed < 300) {
            alpha = elapsed / 300f;
        } else if (elapsed > EMOTE_DURATION - 600) {
            alpha = (EMOTE_DURATION - elapsed) / 600f;
        } else {
            alpha = 1f;
        }
        alpha = Math.max(0f, Math.min(1f, alpha));
        int a = (int)(alpha * 255);

        String text = activeEmote;
        int textW = mc.textRenderer.getWidth(text);
        int boxW = textW + 20, boxH = 22;
        int bx = sw / 2 - boxW / 2;
        int by = sh / 2 + 40; // poniżej celownika

        // Tło
        ctx.fill(bx, by, bx + boxW, by + boxH, (a << 24 | 0x001a0a3e));
        // Linia górna (fioletowy akcent)
        ctx.fill(bx, by, bx + boxW, by + 1, (a << 24 | 0x007c3aed));
        ctx.fill(bx, by + boxH - 1, bx + boxW, by + boxH, (a << 24 | 0x007c3aed));
        // Tekst
        ctx.drawCenteredTextWithShadow(mc.textRenderer, text, sw / 2, by + 7,
            (a << 24 | 0x00c4b5fd));
    }

    // ─── CROSSHAIR ────────────────────────────────────────────────────────────

    private void renderCrosshair(DrawContext ctx, MinecraftClient mc, OnyxConfig cfg) {
        int cx = mc.getWindow().getScaledWidth()  / 2;
        int cy = mc.getWindow().getScaledHeight() / 2;
        int color = OnyxConfig.hexToArgb(cfg.crosshairColor);
        int s = cfg.crosshairSize;

        switch (cfg.crosshairStyle) {
            case "dot"    -> ctx.fill(cx - 1, cy - 1, cx + 1, cy + 1, color);
            case "circle" -> {
                for (int i = 0; i < 360; i += 10) {
                    double rad = Math.toRadians(i);
                    int px = cx + (int)(Math.cos(rad) * s);
                    int py = cy + (int)(Math.sin(rad) * s);
                    ctx.fill(px, py, px + 1, py + 1, color);
                }
            }
            case "cross"  -> {
                ctx.fill(cx - s, cy, cx + s, cy + 1, color);
                ctx.fill(cx, cy - s, cx + 1, cy + s, color);
            }
            case "arrow"  -> {
                ctx.fill(cx - s, cy, cx + s, cy + 1, color);
                ctx.fill(cx, cy - s, cx + 1, cy + s, color);
                ctx.fill(cx - 2, cy - 2, cx + 2, cy + 2, color);
            }
        }
    }

    // ─── MINIMAP ──────────────────────────────────────────────────────────────

    private void renderMinimap(DrawContext ctx, MinecraftClient mc, OnyxConfig cfg) {
        if (mc.player == null || mc.world == null) return;
        int mx = cfg.minimapPos[0], my = cfg.minimapPos[1];
        int size = cfg.minimapSize;
        int playerX = MathHelper.floor(mc.player.getX());
        int playerZ = MathHelper.floor(mc.player.getZ());

        // Tło
        ctx.fill(mx - 2, my - 2, mx + size + 2, my + size + 2, 0xaa000000);
        ctx.fill(mx, my, mx + size, my + size, 0x88111122);
        // Ramka
        ctx.fill(mx - 2, my - 2, mx + size + 2, my - 1, 0xff7c3aed);
        ctx.fill(mx - 2, my + size + 1, mx + size + 2, my + size + 2, 0xff7c3aed);
        ctx.fill(mx - 2, my - 1, mx - 1, my + size + 1, 0xff7c3aed);
        ctx.fill(mx + size + 1, my - 1, mx + size + 2, my + size + 1, 0xff7c3aed);

        int halfSize = size / 2;
        for (int dx = -halfSize; dx < halfSize; dx += 2) {
            for (int dz = -halfSize; dz < halfSize; dz += 2) {
                int wx = playerX + dx, wz = playerZ + dz;
                int blockColor = getMapColor(mc, wx, wz);
                int px = mx + halfSize + dx, pz = my + halfSize + dz;
                if (px >= mx && px < mx + size && pz >= my && pz < my + size) {
                    ctx.fill(px, pz, px + 2, pz + 2, blockColor);
                }
            }
        }

        // Gracz (środek)
        ctx.fill(mx + halfSize - 1, my + halfSize - 1, mx + halfSize + 2, my + halfSize + 2, 0xffff5555);
        ctx.drawTextWithShadow(mc.textRenderer, playerX + ", " + playerZ, mx, my + size + 3, 0xff888888);
    }

    private int getMapColor(MinecraftClient mc, int x, int z) {
        try {
            int maxY = mc.world.getTopY();
            for (int y = maxY - 1; y > 0; y--) {
                var pos   = new net.minecraft.util.math.BlockPos(x, y, z);
                var state = mc.world.getBlockState(pos);
                if (!state.isAir()) {
                    String id = net.minecraft.registry.Registries.BLOCK.getId(state.getBlock()).getPath();
                    if (id.contains("grass") || id.contains("leaves")) return 0xff3a7d44;
                    if (id.contains("water"))   return 0xff2563eb;
                    if (id.contains("sand"))    return 0xfff5e642;
                    if (id.contains("stone") || id.contains("cobble")) return 0xff888888;
                    if (id.contains("wood")  || id.contains("log"))    return 0xff8b5e3c;
                    if (id.contains("snow")  || id.contains("ice"))    return 0xffddddff;
                    if (id.contains("lava"))    return 0xffff6600;
                    return 0xff555555;
                }
            }
        } catch (Exception ignored) {}
        return 0xff111122;
    }

    // ─── HELPERS ──────────────────────────────────────────────────────────────

    private void renderEl(DrawContext ctx, MinecraftClient mc, String id,
                           String text, int color, OnyxConfig cfg) {
        int[] pos   = cfg.getPos(id);
        float scale = cfg.getScale(id);
        int bgColor = cfg.getBgColor(id);
        int x = pos[0], y = pos[1];
        int textW = mc.textRenderer.getWidth(text);
        int textH = mc.textRenderer.fontHeight;

        ctx.getMatrices().push();
        ctx.getMatrices().scale(scale, scale, 1f);
        int sx = (int)(x / scale), sy = (int)(y / scale);
        if ((bgColor >> 24 & 0xff) > 0)
            ctx.fill(sx - 2, sy - 2, sx + textW + 2, sy + textH + 2, bgColor);
        ctx.drawTextWithShadow(mc.textRenderer, text, sx, sy, color);
        ctx.getMatrices().pop();
    }

    private int getPing(MinecraftClient mc) {
        try {
            if (mc.getNetworkHandler() == null || mc.player == null) return 0;
            var entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            return entry != null ? entry.getLatency() : 0;
        } catch (Exception e) { return 0; }
    }

    private String yawToDir(float yaw) {
        if (yaw < 22.5  || yaw >= 337.5) return "S";
        if (yaw < 67.5)  return "SW";
        if (yaw < 112.5) return "W";
        if (yaw < 157.5) return "NW";
        if (yaw < 202.5) return "N";
        if (yaw < 247.5) return "NE";
        if (yaw < 292.5) return "E";
        return "SE";
    }

    private int rainbowColor(float hue) {
        hue = hue % 1.0f;
        float[] rgb = hsvToRgb(hue, 1f, 1f);
        return 0xff000000 | ((int)(rgb[0]*255) << 16) | ((int)(rgb[1]*255) << 8) | (int)(rgb[2]*255);
    }

    private float[] hsvToRgb(float h, float s, float v) {
        int i = (int)(h * 6);
        float f = h*6-i, p = v*(1-s), q = v*(1-f*s), t = v*(1-(1-f)*s);
        return switch (i % 6) {
            case 0 -> new float[]{v,t,p}; case 1 -> new float[]{q,v,p};
            case 2 -> new float[]{p,v,t}; case 3 -> new float[]{p,q,v};
            case 4 -> new float[]{t,p,v}; default -> new float[]{v,p,q};
        };
    }
}