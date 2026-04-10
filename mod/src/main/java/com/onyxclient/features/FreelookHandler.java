package com.onyxclient.features;

import com.onyxclient.OnyxClientMod;
import net.minecraft.client.MinecraftClient;

/**
 * Obsługuje funkcję Freelook - klawisz V
 * Pozwala rozglądać się bez obrotu gracza
 */
public class FreelookHandler {

    private static boolean isFreelooking = false;
    private static float savedYaw = 0f;
    private static float savedPitch = 0f;
    private static float freelookYaw = 0f;
    private static float freelookPitch = 0f;

    public static void tick(MinecraftClient mc) {
        if (!OnyxClientMod.config.isEnabled("freelook")) {
            if (isFreelooking) {
                stopFreelook(mc);
            }
            return;
        }

        // Sprawdź czy klawisz freelook jest wciśnięty
        boolean shouldFreelook = OnyxClientMod.freelookKey != null && OnyxClientMod.freelookKey.isPressed();

        if (shouldFreelook && !isFreelooking) {
            startFreelook(mc);
        } else if (!shouldFreelook && isFreelooking) {
            stopFreelook(mc);
        }

        // Podczas freelook, zapisuj aktualną rotację kamery
        if (isFreelooking && mc.player != null) {
            freelookYaw = mc.player.getYaw();
            freelookPitch = mc.player.getPitch();
        }
    }

    private static void startFreelook(MinecraftClient mc) {
        if (mc.player == null) return;
        savedYaw = mc.player.getYaw();
        savedPitch = mc.player.getPitch();
        freelookYaw = savedYaw;
        freelookPitch = savedPitch;
        isFreelooking = true;
    }

    private static void stopFreelook(MinecraftClient mc) {
        if (mc.player == null) return;
        // Przywróć oryginalną rotację
        mc.player.setYaw(savedYaw);
        mc.player.setPitch(savedPitch);
        isFreelooking = false;
    }

    public static boolean isFreelooking() {
        return isFreelooking;
    }

    public static float getSavedYaw() {
        return savedYaw;
    }

    public static float getSavedPitch() {
        return savedPitch;
    }

    public static float getFreelookYaw() {
        return freelookYaw;
    }

    public static float getFreelookPitch() {
        return freelookPitch;
    }
}
