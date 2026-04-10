package com.onyxclient.hud;

import com.onyxclient.OnyxClientMod;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/**
 * Emote Wheel — otwierasz klawiszem B.
 * Najedź na emotkę i puść przycisk żeby ją zagrać,
 * albo wciśnij Num1-Num8.
 */
public class EmoteWheelScreen extends Screen {

    private static final String[][] EMOTES = {
        { "👋", "Machanie"     },
        { "🕺", "Taniec"       },
        { "🤝", "Uścisk"       },
        { "💪", "Flex"         },
        { "🙌", "Oklaski"      },
        { "🎉", "Świętowanie"  },
        { "😴", "Spanie"       },
        { "🫡", "Salut"        },
        { "🤣", "Śmiech"       },
        { "🧎", "Klęczenie"    },
        { "🏃", "Sprint"       },
        { "🤸", "Salto"        },
    };

    private int hoveredEmote = -1;
    private int cx, cy;
    private static final int RADIUS    = 110;
    private static final int ITEM_SIZE = 56;

    // Animacja otwierania
    private long openTime;
    private static final long OPEN_ANIM_MS = 200;

    public EmoteWheelScreen() {
        super(Text.literal("Emote Wheel"));
    }

    @Override
    protected void init() {
        cx = width  / 2;
        cy = height / 2;
        openTime = System.currentTimeMillis();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        float anim = Math.min(1f, (now - openTime) / (float) OPEN_ANIM_MS);
        // Easing out cubic
        anim = 1f - (1f - anim) * (1f - anim) * (1f - anim);

        // Ciemna nakładka z gradientem
        int overlayA = (int)(0x99 * anim);
        ctx.fill(0, 0, width, height, (overlayA << 24));

        // Tytuł z lepszym designem
        int titleY = cy - RADIUS - 32;
        int titleW = textRenderer.getWidth("Wybierz emotkę") + 40;
        ctx.fill(cx - titleW / 2, titleY - 4, cx + titleW / 2, titleY + 16, (int)(0xee * anim) << 24 | 0x001a0a3e);
        ctx.fill(cx - titleW / 2, titleY - 4, cx + titleW / 2, titleY - 3, (int)(0xff * anim) << 24 | 0x007c3aed);
        ctx.drawCenteredTextWithShadow(textRenderer,
            "§5✦ §d§lWYBIERZ EMOTKĘ §5✦",
            cx, titleY, (int)(0xff * anim) << 24 | 0x00ffffff);
        ctx.drawCenteredTextWithShadow(textRenderer,
            "§8§o[B] zamknij  §7│  §8§o[1-9] szybki wybór",
            cx, titleY + 10, (int)(0xff * anim) << 24 | 0x00888899);

        hoveredEmote = -1;
        int count = EMOTES.length;

        for (int i = 0; i < count; i++) {
            double angle  = (2 * Math.PI * i / count) - Math.PI / 2;
            float  radius = RADIUS * anim;
            int    ex     = cx + (int)(Math.cos(angle) * radius);
            int    ey     = cy + (int)(Math.sin(angle) * radius);

            int half = ITEM_SIZE / 2;
            int x1 = ex - half, y1 = ey - half;
            int x2 = ex + half, y2 = ey + half;

            boolean hovered = mouseX >= x1 && mouseX <= x2 && mouseY >= y1 && mouseY <= y2;
            if (hovered) hoveredEmote = i;

            // Glow effect przy hover - większy i bardziej widoczny
            if (hovered) {
                ctx.fill(x1 - 6, y1 - 6, x2 + 6, y2 + 6, 0x557c3aed);
                ctx.fill(x1 - 3, y1 - 3, x2 + 3, y2 + 3, 0x887c3aed);
            }

            // Tło slotu z gradientem
            int bg = hovered ? 0xee2d0f6b : 0xcc0d0d22;
            ctx.fill(x1, y1, x2, y2, (int)(((bg >> 24 & 0xff) * anim) << 24) | (bg & 0x00ffffff));

            // Górna jasna krawędź przy hover
            if (hovered) {
                ctx.fill(x1 + 1, y1 + 1, x2 - 1, y1 + 3, (int)(0xff * anim) << 24 | 0x00a78bfa);
            }

            // Ramka
            int border = hovered ? 0xffa78bfa : 0x66a78bfa;
            int borderA = (int)(((border >> 24 & 0xff) * anim)) << 24;
            // Górna i dolna
            ctx.fill(x1, y1, x2, y1 + 1, borderA | (border & 0x00ffffff));
            ctx.fill(x1, y2 - 1, x2, y2,  borderA | (border & 0x00ffffff));
            // Lewa i prawa
            ctx.fill(x1, y1, x1 + 1, y2,  borderA | (border & 0x00ffffff));
            ctx.fill(x2 - 1, y1, x2, y2,  borderA | (border & 0x00ffffff));

            int textA = (int)(0xff * anim) << 24;
            // Ikona emotki - większa przy hover
            String emoji = EMOTES[i][0];
            int emojiSize = hovered ? 20 : 16;
            // Symulacja większego emoji przez podwójne rysowanie z offsetem
            if (hovered) {
                ctx.drawCenteredTextWithShadow(textRenderer,
                    emoji, ex, ey - 14, textA | 0x00ffffff);
            } else {
                ctx.drawCenteredTextWithShadow(textRenderer,
                    emoji, ex, ey - 12, textA | 0x00ffffff);
            }
            
            // Nazwa
            ctx.drawCenteredTextWithShadow(textRenderer,
                (hovered ? "§f§l" : "§7") + EMOTES[i][1], ex, ey + 2, textA | 0x00ffffff);
            
            // Keybind w ładniejszym stylu
            String keyText;
            if (i < 9) {
                keyText = "[" + (i + 1) + "]";
            } else if (i == 9) {
                keyText = "[0]";
            } else if (i == 10) {
                keyText = "[-]";
            } else {
                keyText = "[=]";
            }
            int keyW = textRenderer.getWidth(keyText) + 4;
            if (hovered) {
                ctx.fill(ex - keyW / 2, ey + 12, ex + keyW / 2, ey + 20, (int)(0xaa * anim) << 24 | 0x001a0a3e);
                ctx.fill(ex - keyW / 2, ey + 12, ex + keyW / 2, ey + 13, (int)(0x88 * anim) << 24 | 0x007c3aed);
            }
            ctx.drawCenteredTextWithShadow(textRenderer,
                (hovered ? "§d" : "§8") + keyText, ex, ey + 13, textA | 0x00ffffff);
        }

        // Środkowy okrąg - lepszy design
        int midSize = 28;
        int midA = (int)(0xee * anim);
        // Glow wokół środka
        ctx.fill(cx - midSize - 4, cy - midSize - 4, cx + midSize + 4, cy + midSize + 4,
            (int)(0x44 * anim) << 24 | 0x007c3aed);
        // Tło środka
        ctx.fill(cx - midSize, cy - midSize, cx + midSize, cy + midSize,
            (midA << 24) | 0x001a0a3e);
        // Ramka środka
        ctx.fill(cx - midSize, cy - midSize, cx + midSize, cy - midSize + 1,
            (midA << 24) | 0x007c3aed);
        ctx.fill(cx - midSize, cy + midSize - 1, cx + midSize, cy + midSize,
            (midA << 24) | 0x007c3aed);
        ctx.fill(cx - midSize, cy - midSize, cx - midSize + 1, cy + midSize,
            (midA << 24) | 0x007c3aed);
        ctx.fill(cx + midSize - 1, cy - midSize, cx + midSize, cy + midSize,
            (midA << 24) | 0x007c3aed);
        // Logo w środku
        ctx.drawCenteredTextWithShadow(textRenderer, "§5§l✦", cx, cy - 6,
            (int)(0xff * anim) << 24 | 0x00a78bfa);
        ctx.drawCenteredTextWithShadow(textRenderer, "§8ONYX", cx, cy + 4,
            (int)(0xff * anim) << 24 | 0x00666677);

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (hoveredEmote >= 0) {
            OnyxClientMod.hudManager.playEmote(hoveredEmote);
            this.close();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // ESC lub B zamyka
        if (keyCode == 256 || keyCode == 66) { this.close(); return true; }
        
        // Num 1-9, 0 (dla 10), -, = (dla 11, 12)
        if (keyCode >= 320 && keyCode <= 333) {
            int idx = keyCode - 320;
            if (idx < EMOTES.length) {
                OnyxClientMod.hudManager.playEmote(idx);
                this.close();
                return true;
            }
        }
        
        // Cyfry 1-9 (nad literami)
        if (keyCode >= 49 && keyCode <= 57) {
            int idx = keyCode - 49;
            if (idx < EMOTES.length) {
                OnyxClientMod.hudManager.playEmote(idx);
                this.close();
                return true;
            }
        }
        
        // 0 dla 10-tej emotki
        if (keyCode == 48) {
            if (9 < EMOTES.length) {
                OnyxClientMod.hudManager.playEmote(9);
                this.close();
                return true;
            }
        }
        
        // - dla 11-tej emotki
        if (keyCode == 45) {
            if (10 < EMOTES.length) {
                OnyxClientMod.hudManager.playEmote(10);
                this.close();
                return true;
            }
        }
        
        // = dla 12-tej emotki
        if (keyCode == 61) {
            if (11 < EMOTES.length) {
                OnyxClientMod.hudManager.playEmote(11);
                this.close();
                return true;
            }
        }
        
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() { return false; }
}