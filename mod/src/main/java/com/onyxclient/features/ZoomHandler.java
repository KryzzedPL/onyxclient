package com.onyxclient.features;

import com.onyxclient.OnyxClientMod;
import net.minecraft.client.MinecraftClient;

/**
 * Obsługuje funkcję Zoom (przybliżenie) - klawisz C
 */
public class ZoomHandler {

    private static boolean isZooming = false;
    private static double savedFov = 70.0;
    private static final double ZOOM_FOV = 20.0;

    public static void tick(MinecraftClient mc) {
        if (!OnyxClientMod.config.isEnabled("zoom")) {
            if (isZooming) {
                // Przywróć FOV
                if (mc.options != null) {
                    mc.options.getFov().setValue((int)savedFov);
                }
                isZooming = false;
            }
            return;
        }

        // Sprawdź czy klawisz zoom jest wciśnięty
        boolean shouldZoom = OnyxClientMod.zoomKey != null && OnyxClientMod.zoomKey.isPressed();

        if (shouldZoom && !isZooming) {
            // Rozpocznij zoom
            if (mc.options != null) {
                savedFov = mc.options.getFov().getValue();
                mc.options.getFov().setValue((int)ZOOM_FOV);
            }
            isZooming = true;
        } else if (!shouldZoom && isZooming) {
            // Zakończ zoom
            if (mc.options != null) {
                mc.options.getFov().setValue((int)savedFov);
            }
            isZooming = false;
        }
    }

    public static boolean isZooming() {
        return isZooming;
    }
}
