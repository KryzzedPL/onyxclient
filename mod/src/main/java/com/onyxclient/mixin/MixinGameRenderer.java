package com.onyxclient.mixin;

import com.onyxclient.OnyxClientMod;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin do GameRenderer - obsługuje No Hurt Camera i Zoom
 */
@Mixin(GameRenderer.class)
public class MixinGameRenderer {

    /**
     * Wyłącza trząsanie kamerą przy otrzymaniu obrażeń
     */
    @Inject(method = "bobView", at = @At("HEAD"), cancellable = true)
    private void onBobView(CallbackInfo ci) {
        if (OnyxClientMod.config.isEnabled("noHurtCam")) {
            ci.cancel();
        }
    }

    /**
     * Wyłącza efekt tilt przy otrzymaniu obrażeń
     */
    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void onTiltViewWhenHurt(CallbackInfo ci) {
        if (OnyxClientMod.config.isEnabled("noHurtCam")) {
            ci.cancel();
        }
    }
}
