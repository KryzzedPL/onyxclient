package com.onyxclient;

import com.onyxclient.hud.HudEditor;
import com.onyxclient.hud.HudManager;
import com.onyxclient.config.OnyxConfig;
import com.onyxclient.render.RenderFeatures;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

public class OnyxClientMod implements ClientModInitializer {

    public static final String MOD_ID = "onyxclient";
    public static OnyxConfig     config;
    public static HudManager     hudManager;
    public static RenderFeatures renderFeatures;

    // Keybindings
    public static KeyBinding hudEditorKey;
    public static KeyBinding emoteMenuKey;
    public static KeyBinding zoomKey;
    public static KeyBinding freelookKey;

    // Emote wheel keys (1-6)
    public static KeyBinding[] emoteKeys = new KeyBinding[6];

    // CPS — śledzimy stan przycisku myszy żeby nie liczyć tylko trafień w entity
    private static boolean leftMouseWasDown = false;

    @Override
    public void onInitializeClient() {
        config         = OnyxConfig.load();
        hudManager     = new HudManager();
        renderFeatures = new RenderFeatures();

        // ── Keybindings ───────────────────────────────────────────────────────

        hudEditorKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.onyxclient.hud_editor",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_SHIFT,
            "category.onyxclient"
        ));

        emoteMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.onyxclient.emote_menu",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            "category.onyxclient"
        ));

        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.onyxclient.zoom",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_C,
            "category.onyxclient"
        ));

        freelookKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.onyxclient.freelook",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            "category.onyxclient"
        ));

        int[] defaultEmoteKeys = {
            GLFW.GLFW_KEY_KP_1, GLFW.GLFW_KEY_KP_2, GLFW.GLFW_KEY_KP_3,
            GLFW.GLFW_KEY_KP_4, GLFW.GLFW_KEY_KP_5, GLFW.GLFW_KEY_KP_6
        };
        for (int i = 0; i < 6; i++) {
            emoteKeys[i] = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.onyxclient.emote_" + (i + 1),
                InputUtil.Type.KEYSYM,
                defaultEmoteKeys[i],
                "category.onyxclient"
            ));
        }

        // ── Tick handler ──────────────────────────────────────────────────────
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            hudManager.tick();
            renderFeatures.tick(client);

            // Zoom handler
            com.onyxclient.features.ZoomHandler.tick(client);
            
            // Freelook handler
            com.onyxclient.features.FreelookHandler.tick(client);

            // ── CPS — sprawdzaj stan LPM każdy tick (nie tylko przy trafieniu) ──
            // To wykrywa każde kliknięcie LPM, w tym w bloki i powietrze
            if (client.currentScreen == null && client.world != null) {
                boolean leftDown = GLFW.glfwGetMouseButton(
                    client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT
                ) == GLFW.GLFW_PRESS;

                if (leftDown && !leftMouseWasDown) {
                    // Właśnie wciśnięto LPM
                    hudManager.onLeftClick();
                }
                leftMouseWasDown = leftDown;
            } else {
                leftMouseWasDown = false;
            }

            // HUD Editor
            if (hudEditorKey.wasPressed()) {
                if (client.world != null && client.player != null) {
                    client.setScreen(new HudEditor(client.currentScreen));
                }
            }

            // Emote menu
            if (emoteMenuKey.wasPressed() && client.world != null) {
                client.setScreen(new com.onyxclient.hud.EmoteWheelScreen());
            }

            // Quick emotes (Num 1-6)
            for (int i = 0; i < emoteKeys.length; i++) {
                if (emoteKeys[i].wasPressed() && client.world != null) {
                    hudManager.playEmote(i);
                }
            }

            // Death coords tracking
            if (client.player != null && client.player.isDead()) {
                int x = (int) client.player.getX();
                int y = (int) client.player.getY();
                int z = (int) client.player.getZ();
                String coord = x + ", " + y + ", " + z;
                if (config.deathCoords.isEmpty() ||
                    !config.deathCoords.get(config.deathCoords.size() - 1).equals(coord)) {
                    config.deathCoords.add(coord);
                    if (config.deathCoords.size() > 10) config.deathCoords.remove(0);
                    config.save();
                }
            }
        });

        // ── HUD render ────────────────────────────────────────────────────────
        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.currentScreen == null) {
                float tickDelta = tickCounter.getTickDelta(true);
                hudManager.render(drawContext, tickDelta);
                renderFeatures.renderHud(drawContext);
            }
        });

        // ── Attack entity — combo + kill (CPS już zliczane wyżej) ─────────────
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (entity instanceof LivingEntity living) {
                hudManager.onHitEntity();
                if (living.getHealth() <= 0) hudManager.onKill();
            }
            return ActionResult.PASS;
        });

        // ── World render ──────────────────────────────────────────────────────
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            renderFeatures.renderWorld(context);
        });
    }
}