package com.onyxclient.mixin;

import com.onyxclient.OnyxClientMod;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin do ClientPlayerInteractionManager - obsługuje Fast Place
 */
@Mixin(ClientPlayerInteractionManager.class)
public class MixinClientPlayerInteractionManager {

    @Shadow
    private int blockBreakingCooldown;

    /**
     * Usuwa cooldown na stawianie bloków
     */
    @Inject(method = "getBlockBreakingProgress", at = @At("HEAD"))
    private void onGetBlockBreakingProgress(CallbackInfoReturnable<Float> cir) {
        if (OnyxClientMod.config.isEnabled("fastplace")) {
            blockBreakingCooldown = 0;
        }
    }
}
