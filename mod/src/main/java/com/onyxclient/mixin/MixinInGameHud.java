package com.onyxclient.mixin;

import com.onyxclient.OnyxClientMod;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin do InGameHud - obsługuje No Pumpkin Overlay
 */
@Mixin(InGameHud.class)
public class MixinInGameHud {

    /**
     * Wyłącza nakładkę dynie na ekranie
     */
    @Inject(method = "renderOverlay", at = @At("HEAD"), cancellable = true)
    private void onRenderOverlay(DrawContext context, Identifier texture, float opacity, CallbackInfo ci) {
        if (OnyxClientMod.config.isEnabled("noPumpkin")) {
            // Sprawdź czy to nakładka dynie
            if (texture.toString().contains("pumpkin")) {
                ci.cancel();
            }
        }
    }
}
