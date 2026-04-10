package com.onyxclient.mixin;

import com.onyxclient.OnyxClientMod;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin do BackgroundRenderer - obsługuje No Fog
 */
@Mixin(BackgroundRenderer.class)
public class MixinBackgroundRenderer {

    /**
     * Wyłącza mgłę w grze
     */
    @Inject(method = "applyFog", at = @At("HEAD"), cancellable = true)
    private static void onApplyFog(Camera camera, BackgroundRenderer.FogType fogType, float viewDistance, boolean thickFog, float tickDelta, CallbackInfo ci) {
        if (OnyxClientMod.config.isEnabled("nofog")) {
            ci.cancel();
        }
    }
}
