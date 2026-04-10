package com.onyxclient.hud;

import com.onyxclient.OnyxClientMod;
import com.onyxclient.config.OnyxConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.Map;

/**
 * OnyxClient Settings Screen.
 * Otwierany przez przycisk ONYX w HUD Editorze.
 * Zakładki: HUD | Kolory | Visual | Misc
 */
public class OnyxSettingsScreen extends Screen {

    private final Screen parent;
    private OnyxConfig cfg;

    private static final String[] TABS = { "HUD", "Kolory", "Visual", "Misc" };
    private int activeTab = 0;
    private static final int TAB_H = 28;

    private int panelX, panelY;
    private static final int PANEL_W = 480, PANEL_H = 350;

    private int scrollY = 0;

    // HUD elements [id, name, icon]
    private static final String[][] HUD_ELEMENTS = {
        { "fps",       "FPS Counter",     "⚡" },
        { "ping",      "Ping / Latency",  "📶" },
        { "coords",    "Koordinaty XYZ",  "📍" },
        { "armor",     "Pancerz",         "🛡" },
        { "speed",     "Prędkość",        "💨" },
        { "direction", "Kierunek",        "🧭" },
        { "cps",       "CPS Counter",     "🖱" },
        { "time",      "Zegar",           "🕐" },
        { "tps",       "TPS Serwera",     "📡" },
        { "reach",     "Zasięg",          "📏" },
        { "combo",     "Combo",           "⚔" },
        { "kills",     "Kill Counter",    "💀" },
        { "potions",   "Efekty mikstur",  "🧪" },
        { "deathcoord","Koordynaty śmierci","☠" },
    };

    // Visual options (legit) [id, name, description]
    private static final String[][] VISUAL_OPTIONS = {
        { "fullbright",    "Fullbright",        "Maksymalna jasność w ciemności" },
        { "nofog",         "No Fog",            "Usuwa mgłę w grze" },
        { "zoom",          "Zoom [C]",          "Przybliżenie — wciśnij C" },
        { "freelook",      "Freelook [V]",      "Rozglądaj się bez obrotu gracza" },
        { "fastplace",     "Fast Place",        "Szybsze stawianie bloków" },
        { "noHurtCam",     "No Hurt Camera",    "Wyłącza trząsanie kamerą przy trafieniu" },
        { "noPumpkin",     "No Pumpkin Overlay","Usuwa nakładkę dynie na ekranie" },
        { "hitparticles",  "Hit Particles",     "Pokazuje cząsteczki przy trafieniu" },
    };

    // Misc options [id, name, description]
    private static final String[][] MISC_OPTIONS = {
        { "betterChat",     "Better Chat",      "Ulepszone okno czatu" },
        { "timeChanger",    "Time Changer",     "Zmień porę dnia (kliencko)" },
        { "weatherChanger", "Weather Changer",  "Zmień pogodę (kliencko)" },
        { "chatFilter",     "Chat Filter",      "Filtruj wiadomości w czacie" },
        { "autoSprint",     "Auto Sprint",      "Automatyczny sprint" },
    };

    public OnyxSettingsScreen(Screen parent) {
        super(Text.literal("OnyxClient Settings"));
        this.parent = parent;
        this.cfg = OnyxClientMod.config;
    }

    @Override
    protected void init() {
        panelX = width  / 2 - PANEL_W / 2;
        panelY = height / 2 - PANEL_H / 2;
    }

    // ─── RENDER ───────────────────────────────────────────────────────────────

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Ciemne tło
        ctx.fill(0, 0, width, height, 0xdd050510);

        // Glow za panelem
        ctx.fill(panelX - 8, panelY - 8, panelX + PANEL_W + 8, panelY + PANEL_H + 8, 0x337c3aed);
        ctx.fill(panelX - 4, panelY - 4, panelX + PANEL_W + 4, panelY + PANEL_H + 4, 0x557c3aed);

        // Panel
        ctx.fill(panelX, panelY, panelX + PANEL_W, panelY + PANEL_H, 0xff0d0d2b);

        // Ramka
        ctx.fill(panelX,           panelY,           panelX + PANEL_W,     panelY + 1,           0xff7c3aed);
        ctx.fill(panelX,           panelY + PANEL_H - 1, panelX + PANEL_W, panelY + PANEL_H,     0xff4f46e5);
        ctx.fill(panelX,           panelY,           panelX + 1,           panelY + PANEL_H,     0xff7c3aed);
        ctx.fill(panelX + PANEL_W - 1, panelY,       panelX + PANEL_W,     panelY + PANEL_H,     0xff4f46e5);

        // Nagłówek
        ctx.fill(panelX, panelY, panelX + PANEL_W, panelY + 34, 0xff080618);
        // Dekoracyjna linia w nagłówku
        ctx.fill(panelX + 16, panelY + 30, panelX + PANEL_W - 16, panelY + 31, 0x557c3aed);

        ctx.drawCenteredTextWithShadow(textRenderer,
            "§5✦ §dO§bN§dY§bX §d§lCLIENT §5✦", panelX + PANEL_W / 2, panelY + 10, 0xffffffff);

        // Przycisk zamknij
        boolean closeHov = mouseX >= panelX + PANEL_W - 24 && mouseX <= panelX + PANEL_W - 6
                        && mouseY >= panelY + 6 && mouseY <= panelY + 24;
        ctx.fill(panelX + PANEL_W - 24, panelY + 6, panelX + PANEL_W - 6, panelY + 24,
            closeHov ? 0xccf87171 : 0x33f87171);
        ctx.fill(panelX + PANEL_W - 24, panelY + 6, panelX + PANEL_W - 6, panelY + 7, 0x88f87171);
        ctx.drawCenteredTextWithShadow(textRenderer, "✕",
            panelX + PANEL_W - 15, panelY + 11, closeHov ? 0xffffffff : 0xfff87171);

        // Zakładki
        int tabY = panelY + 34;
        int tabW = PANEL_W / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            int tx = panelX + i * tabW;
            boolean active = i == activeTab;
            boolean hov = mouseX >= tx && mouseX <= tx + tabW && mouseY >= tabY && mouseY <= tabY + TAB_H;
            // Tło zakładki
            ctx.fill(tx, tabY, tx + tabW, tabY + TAB_H,
                active ? 0xff1a0a3e : (hov ? 0xff130728 : 0xff0d0d22));
            // Aktywna zakładka — fioletowy podkreślnik
            if (active) {
                ctx.fill(tx + 2, tabY + TAB_H - 2, tx + tabW - 2, tabY + TAB_H, 0xff7c3aed);
            }
            // Separator między zakładkami
            if (i > 0) ctx.fill(tx, tabY + 4, tx + 1, tabY + TAB_H - 4, 0x337c3aed);

            ctx.drawCenteredTextWithShadow(textRenderer, TABS[i],
                tx + tabW / 2, tabY + (TAB_H - textRenderer.fontHeight) / 2,
                active ? 0xffa78bfa : (hov ? 0xffc4b5fd : 0xff555577));
        }

        // Obszar zawartości
        int contentY = tabY + TAB_H + 2;
        int contentH = PANEL_H - 34 - TAB_H - 4;
        ctx.enableScissor(panelX + 4, contentY, panelX + PANEL_W - 4, contentY + contentH);

        switch (activeTab) {
            case 0 -> renderHudTab   (ctx, mouseX, mouseY, contentY);
            case 1 -> renderColorsTab(ctx, mouseX, mouseY, contentY);
            case 2 -> renderVisualTab(ctx, mouseX, mouseY, contentY);
            case 3 -> renderMiscTab  (ctx, mouseX, mouseY, contentY);
        }

        ctx.disableScissor();
        renderScrollbar(ctx, contentY, contentH);

        super.render(ctx, mouseX, mouseY, delta);
    }

    // ─── TAB: HUD ─────────────────────────────────────────────────────────────

    private void renderHudTab(DrawContext ctx, int mx, int my, int startY) {
        int y = startY - scrollY + 6;
        int x = panelX + 14;

        renderSectionLabel(ctx, "ELEMENTY HUD", x, y);
        y += 16;

        for (String[] el : HUD_ELEMENTS) {
            String id = el[0], name = el[1], icon = el[2];
            boolean enabled = cfg.isEnabled(id);
            boolean rowHov = mx >= panelX + 8 && mx <= panelX + PANEL_W - 8
                          && my >= y - 2 && my <= y + 14;

            // Tło wiersza
            ctx.fill(panelX + 8, y - 2, panelX + PANEL_W - 8, y + 14,
                rowHov ? 0x22a78bfa : (enabled ? 0x11a78bfa : 0x08ffffff));
            // Lewy akcent jeśli włączone
            if (enabled) ctx.fill(panelX + 8, y - 2, panelX + 10, y + 14, 0xff7c3aed);

            ctx.drawTextWithShadow(textRenderer, icon + " §7" + name, x + 4, y,
                enabled ? 0xffc4b5fd : 0xff555577);

            // Skala
            float scale = cfg.getScale(id);
            ctx.drawTextWithShadow(textRenderer, String.format("§8%.1f×", scale),
                panelX + PANEL_W - 112, y, 0xff555566);

            // Toggle
            int btnX = panelX + PANEL_W - 66;
            boolean btnHov = mx >= btnX && mx <= btnX + 50 && my >= y - 1 && my <= y + 12;
            ctx.fill(btnX, y - 1, btnX + 50, y + 12,
                enabled ? (btnHov ? 0xff6d28d9 : 0xff5b21b6) : (btnHov ? 0x66ffffff : 0x33ffffff));
            // Mały wskaźnik "pill"
            ctx.fill(btnX + 2, y + 3, btnX + 10, y + 9,
                enabled ? 0xffa78bfa : 0x44ffffff);
            ctx.drawCenteredTextWithShadow(textRenderer,
                enabled ? "§f§lON" : "§8OFF", btnX + 30, y + 1, 0xffffffff);

            y += 18;
        }
    }

    // ─── TAB: KOLORY ──────────────────────────────────────────────────────────

    private void renderColorsTab(DrawContext ctx, int mx, int my, int startY) {
        int y = startY - scrollY + 6;
        int x = panelX + 14;

        renderSectionLabel(ctx, "KOLORY HUD", x, y);
        y += 16;

        // Rainbow mode
        boolean rbHov = mx >= panelX + 8 && mx <= panelX + PANEL_W - 8
                     && my >= y - 2 && my <= y + 14;
        ctx.fill(panelX + 8, y - 2, panelX + PANEL_W - 8, y + 14, rbHov ? 0x22a78bfa : 0x11ffffff);
        // Tęczowy gradient tekstu (uproszczony)
        ctx.drawTextWithShadow(textRenderer, "🌈 §dR§ba§da§bi§dn§db§do§dw §bM§do§bd§de", x + 4, y, 0xffffffff);
        int rbBtn = panelX + PANEL_W - 66;
        ctx.fill(rbBtn, y - 1, rbBtn + 50, y + 12,
            cfg.rainbowMode ? 0xff5b21b6 : 0x33ffffff);
        ctx.drawCenteredTextWithShadow(textRenderer,
            cfg.rainbowMode ? "§f§lON" : "§8OFF", rbBtn + 25, y + 1, 0xffffffff);
        y += 20;

        ctx.fill(x - 4, y, panelX + PANEL_W - 8, y + 1, 0x33a78bfa);
        y += 8;

        ctx.drawTextWithShadow(textRenderer, "§8Kliknij swatch aby zmienić kolor  §7▸§8 LPM = tekst  §7▸§8 PPM = tło",
            x, y, 0xff333355);
        y += 12;

        for (String[] el : HUD_ELEMENTS) {
            String id = el[0], name = el[1], icon = el[2];
            boolean rowHov = mx >= panelX + 8 && mx <= panelX + PANEL_W - 8
                          && my >= y - 2 && my <= y + 12;
            ctx.fill(panelX + 8, y - 2, panelX + PANEL_W - 8, y + 12,
                rowHov ? 0x11a78bfa : 0x00000000);
            ctx.drawTextWithShadow(textRenderer, icon + " §7" + name, x + 4, y, 0xffaaaacc);

            // Swatch tekst
            int sw1X = panelX + PANEL_W - 80;
            int textColor = cfg.getColor(id);
            ctx.fill(sw1X, y - 1, sw1X + 20, y + 11, textColor | 0xff000000);
            ctx.fill(sw1X, y - 1, sw1X + 20, y, 0x88ffffff);
            ctx.fill(sw1X, y - 1, sw1X + 1, y + 11, 0x88ffffff);

            // Swatch tło
            int sw2X = panelX + PANEL_W - 54;
            int bgColor = cfg.getBgColor(id);
            ctx.fill(sw2X, y - 1, sw2X + 20, y + 11, bgColor | 0x88000000);
            // Kratka dla przezroczystego
            ctx.fill(sw2X, y - 1, sw2X + 20, y, 0x44ffffff);
            ctx.fill(sw2X, y - 1, sw2X + 1, y + 11, 0x44ffffff);
            ctx.drawTextWithShadow(textRenderer, "§8BG", sw2X + 22, y + 1, 0xff333355);

            y += 16;
        }

        // Kolor akcentu
        y += 6;
        ctx.fill(x - 4, y, panelX + PANEL_W - 8, y + 1, 0x33a78bfa);
        y += 8;
        renderSectionLabel(ctx, "KOLOR AKCENTU", x, y);
        y += 14;

        String[] accentHex   = { "#7c3aed", "#2563eb", "#059669", "#dc2626", "#db2777", "#f59e0b" };
        String[] accentNames = { "Fiolet", "Niebieski", "Zielony", "Czerwony", "Różowy", "Złoty" };
        int cx = x;
        for (int i = 0; i < accentHex.length; i++) {
            int col = OnyxConfig.hexToArgb(accentHex[i]);
            boolean active = accentHex[i].equals(cfg.accentColor);
            boolean acHov  = mx >= cx && mx <= cx + 60 && my >= y && my <= y + 24;
            ctx.fill(cx, y, cx + 60, y + 24, (col & 0x00ffffff) | 0xcc000000);
            ctx.fill(cx, y, cx + 60, y + 3, col | 0xff000000);
            if (active || acHov) {
                ctx.fill(cx, y + 21, cx + 60, y + 24, 0xffffffff);
            }
            ctx.drawCenteredTextWithShadow(textRenderer, "§f" + accentNames[i], cx + 30, y + 8, 0xffffffff);
            cx += 64;
        }
    }

    // ─── TAB: VISUAL ──────────────────────────────────────────────────────────

    private void renderVisualTab(DrawContext ctx, int mx, int my, int startY) {
        int y = startY - scrollY + 6;
        int x = panelX + 14;

        renderSectionLabel(ctx, "OPCJE WIZUALNE", x, y);
        y += 16;

        for (String[] opt : VISUAL_OPTIONS) {
            String id = opt[0], name = opt[1], desc = opt[2];
            boolean enabled = cfg.isEnabled(id);
            boolean rowHov = mx >= panelX + 8 && mx <= panelX + PANEL_W - 8
                          && my >= y && my <= y + 22;

            ctx.fill(panelX + 8, y, panelX + PANEL_W - 8, y + 22,
                rowHov ? 0x22a78bfa : (enabled ? 0x11a78bfa : 0x08ffffff));
            if (enabled) ctx.fill(panelX + 8, y, panelX + 10, y + 22, 0xff7c3aed);

            ctx.drawTextWithShadow(textRenderer, "§f" + name, x + 4, y + 3,
                enabled ? 0xffc4b5fd : 0xff888899);
            ctx.drawTextWithShadow(textRenderer, "§8" + desc, x + 4, y + 12, 0xff444466);

            int btnX = panelX + PANEL_W - 66;
            boolean btnH = mx >= btnX && mx <= btnX + 50 && my >= y + 3 && my <= y + 19;
            ctx.fill(btnX, y + 3, btnX + 50, y + 19,
                enabled ? (btnH ? 0xff6d28d9 : 0xff5b21b6) : (btnH ? 0x66ffffff : 0x33ffffff));
            ctx.fill(btnX + 2, y + 7, btnX + 10, y + 15,
                enabled ? 0xffa78bfa : 0x44ffffff);
            ctx.drawCenteredTextWithShadow(textRenderer,
                enabled ? "§f§lON" : "§8OFF", btnX + 30, y + 7, 0xffffffff);

            y += 24;
        }

        // Chunk borders (osobna opcja z checkboxem)
        y += 4;
        ctx.fill(x - 4, y, panelX + PANEL_W - 8, y + 1, 0x33a78bfa);
        y += 8;
        boolean cbHov = mx >= panelX + 8 && mx <= panelX + PANEL_W - 8
                     && my >= y && my <= y + 22;
        boolean cb = cfg.chunkBorders;
        ctx.fill(panelX + 8, y, panelX + PANEL_W - 8, y + 22,
            cbHov ? 0x22a78bfa : (cb ? 0x11a78bfa : 0x08ffffff));
        if (cb) ctx.fill(panelX + 8, y, panelX + 10, y + 22, 0xff7c3aed);
        ctx.drawTextWithShadow(textRenderer, "§fChunk Borders", x + 4, y + 3, cb ? 0xffc4b5fd : 0xff888899);
        ctx.drawTextWithShadow(textRenderer, "§8Pokazuje granice chunków fioletowymi liniami", x + 4, y + 12, 0xff444466);
        int cbBtnX = panelX + PANEL_W - 66;
        ctx.fill(cbBtnX, y + 3, cbBtnX + 50, y + 19, cb ? 0xff5b21b6 : 0x33ffffff);
        ctx.drawCenteredTextWithShadow(textRenderer, cb ? "§f§lON" : "§8OFF", cbBtnX + 30, y + 7, 0xffffffff);
    }

    // ─── TAB: MISC ────────────────────────────────────────────────────────────

    private void renderMiscTab(DrawContext ctx, int mx, int my, int startY) {
        int y = startY - scrollY + 6;
        int x = panelX + 14;

        renderSectionLabel(ctx, "POZOSTAŁE OPCJE", x, y);
        y += 16;

        for (String[] opt : MISC_OPTIONS) {
            String id = opt[0], name = opt[1], desc = opt[2];
            boolean enabled = cfg.isEnabled(id);
            boolean rowHov = mx >= panelX + 8 && mx <= panelX + PANEL_W - 8
                          && my >= y && my <= y + 22;

            ctx.fill(panelX + 8, y, panelX + PANEL_W - 8, y + 22,
                rowHov ? 0x22a78bfa : (enabled ? 0x11a78bfa : 0x08ffffff));
            if (enabled) ctx.fill(panelX + 8, y, panelX + 10, y + 22, 0xff7c3aed);

            ctx.drawTextWithShadow(textRenderer, "§f" + name, x + 4, y + 3, enabled ? 0xffc4b5fd : 0xff888899);
            ctx.drawTextWithShadow(textRenderer, "§8" + desc, x + 4, y + 12, 0xff444466);

            int btnX = panelX + PANEL_W - 66;
            boolean btnH = mx >= btnX && mx <= btnX + 50 && my >= y + 3 && my <= y + 19;
            ctx.fill(btnX, y + 3, btnX + 50, y + 19,
                enabled ? (btnH ? 0xff6d28d9 : 0xff5b21b6) : (btnH ? 0x66ffffff : 0x33ffffff));
            ctx.drawCenteredTextWithShadow(textRenderer, enabled ? "§f§lON" : "§8OFF", btnX + 30, y + 7, 0xffffffff);
            y += 24;
        }

        // Crosshair sekcja
        y += 8;
        ctx.fill(x - 4, y, panelX + PANEL_W - 8, y + 1, 0x33a78bfa);
        y += 8;
        renderSectionLabel(ctx, "CELOWNIK", x, y);
        y += 14;
        String[] styles = { "default", "dot", "circle", "cross", "arrow" };
        String[] styleNames = { "Domyślny", "Kropka", "Okrąg", "Krzyż", "Strzałka" };
        int cx = x;
        for (int i = 0; i < styles.length; i++) {
            boolean active = styles[i].equals(cfg.crosshairStyle);
            boolean shov = mx >= cx && mx <= cx + 68 && my >= y && my <= y + 20;
            ctx.fill(cx, y, cx + 68, y + 20,
                active ? 0xff5b21b6 : (shov ? 0x33a78bfa : 0x22ffffff));
            if (active) ctx.fill(cx, y, cx + 68, y + 1, 0xff7c3aed);
            ctx.drawCenteredTextWithShadow(textRenderer, (active ? "§f" : "§7") + styleNames[i],
                cx + 34, y + 6, 0xffffffff);
            cx += 72;
        }

        // Minimap
        y += 28;
        ctx.fill(x - 4, y, panelX + PANEL_W - 8, y + 1, 0x33a78bfa);
        y += 8;
        boolean mmHov = mx >= panelX + 8 && mx <= panelX + PANEL_W - 8 && my >= y && my <= y + 22;
        boolean mm = cfg.minimapEnabled;
        ctx.fill(panelX + 8, y, panelX + PANEL_W - 8, y + 22, mmHov ? 0x22a78bfa : 0x08ffffff);
        if (mm) ctx.fill(panelX + 8, y, panelX + 10, y + 22, 0xff7c3aed);
        ctx.drawTextWithShadow(textRenderer, "§fMinimap", x + 4, y + 3, mm ? 0xffc4b5fd : 0xff888899);
        ctx.drawTextWithShadow(textRenderer, "§8Mapa w rogu ekranu", x + 4, y + 12, 0xff444466);
        int mmBtnX = panelX + PANEL_W - 66;
        ctx.fill(mmBtnX, y + 3, mmBtnX + 50, y + 19, mm ? 0xff5b21b6 : 0x33ffffff);
        ctx.drawCenteredTextWithShadow(textRenderer, mm ? "§f§lON" : "§8OFF", mmBtnX + 30, y + 7, 0xffffffff);
    }

    // ─── SCROLL + HELPERS ─────────────────────────────────────────────────────

    private void renderSectionLabel(DrawContext ctx, String label, int x, int y) {
        ctx.drawTextWithShadow(textRenderer, "§8§l" + label, x, y, 0xff444466);
    }

    private void renderScrollbar(DrawContext ctx, int contentY, int contentH) {
        int totalH = getTotalContentHeight();
        if (totalH <= contentH) return;
        int sbH = Math.max(20, contentH * contentH / totalH);
        int sbY = contentY + scrollY * (contentH - sbH) / Math.max(1, totalH - contentH);
        ctx.fill(panelX + PANEL_W - 5, contentY, panelX + PANEL_W - 2, contentY + contentH, 0x22ffffff);
        ctx.fill(panelX + PANEL_W - 5, sbY, panelX + PANEL_W - 2, sbY + sbH, 0x887c3aed);
    }

    private int getTotalContentHeight() {
        return switch (activeTab) {
            case 0 -> HUD_ELEMENTS.length    * 18 + 30;
            case 1 -> HUD_ELEMENTS.length    * 16 + 120;
            case 2 -> VISUAL_OPTIONS.length  * 24 + 80;
            case 3 -> MISC_OPTIONS.length    * 24 + 160;
            default -> 200;
        };
    }

    // ─── INPUT ────────────────────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int mx = (int) mouseX, my = (int) mouseY;
        int tabY = panelY + 34;
        int tabW = PANEL_W / TABS.length;
        int contentY = tabY + TAB_H + 2;

        // Zamknij
        if (mx >= panelX + PANEL_W - 24 && mx <= panelX + PANEL_W - 6
         && my >= panelY + 6 && my <= panelY + 24) {
            cfg.save(); client.setScreen(parent); return true;
        }

        // Zakładki
        if (my >= tabY && my <= tabY + TAB_H) {
            int tab = (mx - panelX) / tabW;
            if (tab >= 0 && tab < TABS.length) {
                activeTab = tab; scrollY = 0; return true;
            }
        }

        int y = contentY - scrollY + 6;
        int x = panelX + 14;

        if (activeTab == 0) {
            y += 16;
            for (String[] el : HUD_ELEMENTS) {
                String id = el[0];
                int btnX = panelX + PANEL_W - 66;
                if (mx >= btnX && mx <= btnX + 50 && my >= y - 1 && my <= y + 12) {
                    cfg.enabled.put(id, !cfg.isEnabled(id)); cfg.save(); return true;
                }
                int scaleX = panelX + PANEL_W - 112;
                if (mx >= scaleX && mx <= scaleX + 40 && my >= y && my <= y + 10) {
                    float s = cfg.getScale(id);
                    cfg.scales.put(id, button == 0 ? Math.min(3f, s + 0.25f) : Math.max(0.5f, s - 0.25f));
                    cfg.save(); return true;
                }
                y += 18;
            }
        } else if (activeTab == 1) {
            y += 16;
            // Rainbow toggle
            int rbBtn = panelX + PANEL_W - 66;
            if (mx >= rbBtn && mx <= rbBtn + 50 && my >= y - 1 && my <= y + 12) {
                cfg.rainbowMode = !cfg.rainbowMode; cfg.save(); return true;
            }
            y += 20 + 8 + 12;
            for (String[] el : HUD_ELEMENTS) {
                String id = el[0];
                int sw1X = panelX + PANEL_W - 80;
                if (mx >= sw1X && mx <= sw1X + 20 && my >= y - 1 && my <= y + 11) {
                    cycleColor(id, false); return true;
                }
                int sw2X = panelX + PANEL_W - 54;
                if (mx >= sw2X && mx <= sw2X + 20 && my >= y - 1 && my <= y + 11) {
                    cycleColor(id, true); return true;
                }
                y += 16;
            }
            // Akcent
            y += 8 + 8 + 14;
            String[] accentHex = { "#7c3aed","#2563eb","#059669","#dc2626","#db2777","#f59e0b" };
            int cx = x;
            for (String ac : accentHex) {
                if (mx >= cx && mx <= cx + 60 && my >= y && my <= y + 24) {
                    cfg.accentColor = ac; cfg.save(); return true;
                }
                cx += 64;
            }
        } else if (activeTab == 2) {
            y += 16;
            for (String[] opt : VISUAL_OPTIONS) {
                String id = opt[0];
                int btnX = panelX + PANEL_W - 66;
                if (mx >= btnX && mx <= btnX + 50 && my >= y + 3 && my <= y + 19) {
                    cfg.enabled.put(id, !cfg.isEnabled(id)); cfg.save(); return true;
                }
                y += 24;
            }
            // Chunk borders
            y += 4 + 8;
            int cbBtnX = panelX + PANEL_W - 66;
            if (mx >= cbBtnX && mx <= cbBtnX + 50 && my >= y + 3 && my <= y + 19) {
                cfg.chunkBorders = !cfg.chunkBorders; cfg.save(); return true;
            }
        } else if (activeTab == 3) {
            y += 16;
            for (String[] opt : MISC_OPTIONS) {
                String id = opt[0];
                int btnX = panelX + PANEL_W - 66;
                if (mx >= btnX && mx <= btnX + 50 && my >= y + 3 && my <= y + 19) {
                    cfg.enabled.put(id, !cfg.isEnabled(id)); cfg.save(); return true;
                }
                y += 24;
            }
            // Crosshair styles
            y += 8 + 8 + 14;
            String[] styles = { "default","dot","circle","cross","arrow" };
            int cx = x;
            for (String s : styles) {
                if (mx >= cx && mx <= cx + 68 && my >= y && my <= y + 20) {
                    cfg.crosshairStyle = s; cfg.save(); return true;
                }
                cx += 72;
            }
            // Minimap
            y += 28 + 8;
            int mmBtnX = panelX + PANEL_W - 66;
            if (mx >= mmBtnX && mx <= mmBtnX + 50 && my >= y + 3 && my <= y + 19) {
                cfg.minimapEnabled = !cfg.minimapEnabled; cfg.save(); return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double hAmount, double vAmount) {
        int contentH = PANEL_H - 34 - TAB_H - 4;
        int maxScroll = Math.max(0, getTotalContentHeight() - contentH);
        scrollY = (int) Math.max(0, Math.min(maxScroll, scrollY - vAmount * 14));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) { cfg.save(); client.setScreen(parent); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void cycleColor(String id, boolean bg) {
        String[] palette = {
            "#ffffff","#ff5555","#ffaa00","#ffff55",
            "#55ff55","#55ffff","#5555ff","#ff55ff",
            "#c4b5fd","#aaaaaa","#000000","#00000000"
        };
        java.util.Map<String, String> map = bg ? cfg.bgColors : cfg.colors;
        String current = map.getOrDefault(id, "#ffffff");
        int idx = 0;
        for (int i = 0; i < palette.length; i++) {
            if (palette[i].equalsIgnoreCase(current)) { idx = (i + 1) % palette.length; break; }
        }
        map.put(id, palette[idx]);
        cfg.save();
    }

    @Override
    public boolean shouldPause() { return false; }
}