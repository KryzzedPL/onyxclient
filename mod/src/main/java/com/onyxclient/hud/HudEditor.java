package com.onyxclient.hud;

import com.onyxclient.OnyxClientMod;
import com.onyxclient.config.OnyxConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.*;

/**
 * HUD Editor - Right Shift otwiera ten ekran.
 * Przeciągaj elementy HUD po ekranie.
 * Kliknij przycisk ONYX aby otworzyć ustawienia.
 */
public class HudEditor extends Screen {

    private final Screen parent;
    private OnyxConfig cfg;

    private String dragging = null;
    private int dragOffX, dragOffY;

    // Podgląd wartości dla każdego elementu
    private static final Map<String, String> PREVIEWS = Map.ofEntries(
        Map.entry("fps",        "FPS: §a144"),
        Map.entry("ping",       "Ping: §a12ms"),
        Map.entry("coords",     "XYZ: §7100 §8/ §764 §8/ §7-200"),
        Map.entry("armor",      "Pancerz: §f20"),
        Map.entry("speed",      "Speed: §f5.6 b/s"),
        Map.entry("direction",  "Dir: §fN §8(180°)"),
        Map.entry("cps",        "CPS: §f8"),
        Map.entry("time",       "Time: §f12:34:56"),
        Map.entry("tps",        "TPS: §a20.0"),
        Map.entry("reach",      "Reach: §f3.0"),
        Map.entry("combo",      "§d5x §5COMBO!"),
        Map.entry("kills",      "Kills: §c3"),
        Map.entry("potions",    "Speed II §7(45s)"),
        Map.entry("deathcoord", "§c☠ §7100, 64, -200")
    );

    // Przycisk ONYX Settings
    private int btnX, btnY;
    private static final int BTN_W = 160, BTN_H = 40;

    // Animacja przycisku
    private float btnPulse = 0f;

    public HudEditor(Screen parent) {
        super(Text.literal("OnyxClient HUD Editor"));
        this.parent = parent;
        this.cfg = OnyxClientMod.config;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        btnPulse = (btnPulse + delta * 0.05f) % 1.0f;

        // ── Tło z gradientem ─────────────────────────────────────────────────
        // Ciemny gradient od góry do dołu
        for (int i = 0; i < height; i += 2) {
            int alpha = 0xaa + (int)((0x22) * (i / (float)height));
            ctx.fill(0, i, width, i + 2, (alpha << 24) | 0x050510);
        }

        // Siatka kropek z delikatnym gradientem
        for (int x = 0; x < width; x += 20) {
            for (int y = 0; y < height; y += 20) {
                int dist = (int)Math.sqrt((x - width/2) * (x - width/2) + (y - height/2) * (y - height/2));
                int alpha = Math.max(0x11, 0x33 - dist / 50);
                ctx.fill(x, y, x + 2, y + 2, (alpha << 24) | 0xffffff);
            }
        }

        // ── Nagłówek z lepszym designem ──────────────────────────────────────
        // Gradient w nagłówku
        ctx.fill(0, 0, width, 36, 0xee0a0618);
        ctx.fill(0, 0, width, 1, 0xff7c3aed);
        ctx.fill(0, 35, width, 36, 0x887c3aed);
        
        // Dekoracyjne linie po bokach
        ctx.fill(width/2 - 200, 10, width/2 - 180, 11, 0x557c3aed);
        ctx.fill(width/2 + 180, 10, width/2 + 200, 11, 0x557c3aed);
        
        ctx.drawCenteredTextWithShadow(textRenderer,
            "§5✦ §d§lHUD EDITOR §5✦",
            width / 2, 6, 0xffffffff);
        ctx.drawCenteredTextWithShadow(textRenderer,
            "§8Przeciągaj elementy §7│ §8PPM = skala §7│ §8[B] emotki §7│ §8[ESC] zamknij",
            width / 2, 18, 0xff888899);

        // ── Elementy HUD z lepszym designem ──────────────────────────────────
        for (Map.Entry<String, String> entry : PREVIEWS.entrySet()) {
            String id = entry.getKey();
            if (!cfg.isEnabled(id)) continue;

            int[] pos = cfg.getPos(id);
            String preview = entry.getValue();
            int textW = textRenderer.getWidth(preview);
            int textH = textRenderer.fontHeight;
            int px = pos[0], py = pos[1];

            boolean hovered = mouseX >= px - 6 && mouseX <= px + textW + 6
                           && mouseY >= py - 6 && mouseY <= py + textH + 6;
            boolean isDragging = id.equals(dragging);

            // Glow effect przy hover/drag
            if (hovered || isDragging) {
                ctx.fill(px - 8, py - 8, px + textW + 8, py + textH + 8, 0x337c3aed);
            }

            // Tło elementu z gradientem
            int bgColor = isDragging ? 0xee7c3aed : (hovered ? 0xdd4a1d96 : 0xaa0d0d22);
            ctx.fill(px - 5, py - 5, px + textW + 5, py + textH + 5, bgColor);

            // Górna jasna krawędź (highlight)
            if (hovered || isDragging) {
                ctx.fill(px - 5, py - 5, px + textW + 5, py - 4, 0x88a78bfa);
            }

            // Ramka z zaokrąglonymi rogami (symulacja)
            int borderColor = isDragging ? 0xffa78bfa : (hovered ? 0xff7c3aed : 0x66a78bfa);
            // Górna i dolna
            ctx.fill(px - 5, py - 5, px + textW + 5, py - 4, borderColor);
            ctx.fill(px - 5, py + textH + 4, px + textW + 5, py + textH + 5, borderColor);
            // Lewa i prawa
            ctx.fill(px - 5, py - 5, px - 4, py + textH + 5, borderColor);
            ctx.fill(px + textW + 4, py - 5, px + textW + 5, py + textH + 5, borderColor);

            // Tekst z lepszym cieniem
            ctx.drawTextWithShadow(textRenderer, preview, px, py, 0xffffffff);

            // Etykieta ID przy hover - lepszy design
            if (hovered && !isDragging) {
                int labelW = textRenderer.getWidth("§7" + id.toUpperCase()) + 8;
                ctx.fill(px - 2, py - 16, px + labelW, py - 6, 0xee1a0a3e);
                ctx.fill(px - 2, py - 16, px + labelW, py - 15, 0xff7c3aed);
                ctx.drawTextWithShadow(textRenderer, "§7" + id.toUpperCase(), px + 2, py - 13, 0xffc4b5fd);
            }

            // Wskaźnik skali - lepszy design
            float scale = cfg.getScale(id);
            if (scale != 1.0f) {
                String scaleText = String.format("%.1fx", scale);
                int scaleW = textRenderer.getWidth(scaleText) + 4;
                ctx.fill(px + textW + 8, py, px + textW + 8 + scaleW, py + textH, 0xaa1a0a3e);
                ctx.fill(px + textW + 8, py, px + textW + 8 + scaleW, py + 1, 0x887c3aed);
                ctx.drawTextWithShadow(textRenderer,
                    "§d" + scaleText, px + textW + 10, py + 1, 0xffffffff);
            }

            // Ikona przeciągania przy hover
            if (hovered && !isDragging) {
                ctx.drawTextWithShadow(textRenderer, "§8⋮⋮", px - 12, py, 0xff666677);
            }
        }

        // ── Przycisk ONYX Settings - lepszy design ───────────────────────────
        btnX = width / 2 - BTN_W / 2;
        btnY = height / 2 - BTN_H / 2;

        boolean btnHov = mouseX >= btnX && mouseX <= btnX + BTN_W
                      && mouseY >= btnY && mouseY <= btnY + BTN_H;

        // Pulsujący glow - większy i bardziej widoczny
        int glowAlpha = (int)(50 + 40 * Math.sin(btnPulse * Math.PI * 2));
        ctx.fill(btnX - 12, btnY - 12, btnX + BTN_W + 12, btnY + BTN_H + 12,
            (glowAlpha << 24) | 0x7c3aed);
        ctx.fill(btnX - 6, btnY - 6, btnX + BTN_W + 6, btnY + BTN_H + 6,
            ((glowAlpha + 30) << 24) | 0x7c3aed);

        // Tło przycisku z gradientem
        if (btnHov) {
            // Gradient przy hover
            for (int i = 0; i < BTN_H; i++) {
                int alpha = 0xff - (i * 30 / BTN_H);
                ctx.fill(btnX, btnY + i, btnX + BTN_W, btnY + i + 1,
                    (alpha << 24) | 0x6d28d9);
            }
        } else {
            ctx.fill(btnX, btnY, btnX + BTN_W, btnY + BTN_H, 0xff4a1d96);
        }

        // Górna jasna krawędź (highlight) - grubsza
        ctx.fill(btnX, btnY, btnX + BTN_W, btnY + 2, 0xffa78bfa);
        // Dolna ciemna krawędź
        ctx.fill(btnX, btnY + BTN_H - 2, btnX + BTN_W, btnY + BTN_H, 0xff2d0f6b);
        // Boczne krawędzie - grubsze
        ctx.fill(btnX, btnY, btnX + 2, btnY + BTN_H, 0xff7c3aed);
        ctx.fill(btnX + BTN_W - 2, btnY, btnX + BTN_W, btnY + BTN_H, 0xff7c3aed);

        // Dekoracyjne linie wewnętrzne
        ctx.fill(btnX + 4, btnY + 4, btnX + BTN_W - 4, btnY + 5, 0x44ffffff);

        // Tekst przycisku - większy i bardziej wyrazisty
        ctx.drawCenteredTextWithShadow(textRenderer,
            "§d✦ §f§lONYX SETTINGS §d✦",
            btnX + BTN_W / 2, btnY + BTN_H / 2 - 5, 0xffffffff);

        // Podpowiedź pod przyciskiem - lepszy design
        int hintW = textRenderer.getWidth("Kliknij aby otworzyć ustawienia") + 12;
        ctx.fill(btnX + BTN_W / 2 - hintW / 2, btnY + BTN_H + 6,
                 btnX + BTN_W / 2 + hintW / 2, btnY + BTN_H + 18, 0x881a0a3e);
        ctx.fill(btnX + BTN_W / 2 - hintW / 2, btnY + BTN_H + 6,
                 btnX + BTN_W / 2 + hintW / 2, btnY + BTN_H + 7, 0x557c3aed);
        ctx.drawCenteredTextWithShadow(textRenderer,
            "§7Kliknij aby otworzyć ustawienia",
            btnX + BTN_W / 2, btnY + BTN_H + 9, 0xffc4b5fd);

        // ── Legenda - lepszy design ──────────────────────────────────────────
        // Gradient w stopce
        for (int i = 0; i < 28; i++) {
            int alpha = 0xcc - (i * 0x44 / 28);
            ctx.fill(0, height - 28 + i, width, height - 27 + i, (alpha << 24) | 0x050510);
        }
        ctx.fill(0, height - 28, width, height - 27, 0x557c3aed);
        
        // Ikony i tekst legendy
        int legendY = height - 16;
        int spacing = width / 5;
        
        ctx.drawCenteredTextWithShadow(textRenderer,
            "§d⬅ §7LPM §8= §fprzeciągnij",
            spacing, legendY, 0xffffffff);
        ctx.drawCenteredTextWithShadow(textRenderer,
            "§d➡ §7PPM §8= §fzmień skalę",
            spacing * 2, legendY, 0xffffffff);
        ctx.drawCenteredTextWithShadow(textRenderer,
            "§d🎭 §7[B] §8= §femotki",
            spacing * 3, legendY, 0xffffffff);
        ctx.drawCenteredTextWithShadow(textRenderer,
            "§d✕ §7[ESC] §8= §fzamknij",
            spacing * 4, legendY, 0xffffffff);

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int mx = (int) mouseX, my = (int) mouseY;

        // Przycisk ONYX Settings
        if (mx >= btnX && mx <= btnX + BTN_W && my >= btnY && my <= btnY + BTN_H) {
            cfg.save();
            client.setScreen(new OnyxSettingsScreen(this));
            return true;
        }

        // Kliknięcie na element
        for (Map.Entry<String, String> entry : PREVIEWS.entrySet()) {
            String id = entry.getKey();
            if (!cfg.isEnabled(id)) continue;
            int[] pos = cfg.getPos(id);
            int textW = textRenderer.getWidth(entry.getValue());
            int textH = textRenderer.fontHeight;

            if (mx >= pos[0] - 6 && mx <= pos[0] + textW + 6
             && my >= pos[1] - 6 && my <= pos[1] + textH + 6) {
                if (button == 0) {
                    // LPM - przeciąganie
                    dragging = id;
                    dragOffX = mx - pos[0];
                    dragOffY = my - pos[1];
                } else if (button == 1) {
                    // PPM - zmień skalę
                    float s = cfg.getScale(id);
                    s = s >= 2.0f ? 0.5f : s + 0.25f;
                    cfg.scales.put(id, s);
                    cfg.save();
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dX, double dY) {
        if (dragging != null) {
            int nx = Math.max(0, Math.min(width  - 60, (int) mouseX - dragOffX));
            int ny = Math.max(36, Math.min(height - 28, (int) mouseY - dragOffY));
            cfg.positions.put(dragging, new int[]{nx, ny});
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dX, dY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging != null) {
            dragging = null;
            cfg.save();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // ESC lub Right Shift zamyka
        if (keyCode == 256 || keyCode == 344) {
            cfg.save();
            client.setScreen(parent);
            return true;
        }
        // B otwiera koło emotek
        if (keyCode == 66) {
            client.setScreen(new EmoteWheelScreen());
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() { return false; }
}
