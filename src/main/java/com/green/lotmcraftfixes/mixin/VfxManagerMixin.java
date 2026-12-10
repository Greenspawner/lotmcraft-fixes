package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.client.ScaledGravityVfx;
import de.jakob.lotm.network.packets.toClient.ParagonVfxPacket;
import de.jakob.lotm.rendering.paragon.VfxManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Passes a scaled Increase Gravity request (kind 14, mode = percent) on to the effect being created. */
@Mixin(value = VfxManager.class, remap = false)
public abstract class VfxManagerMixin {

    @Inject(method = "spawn", at = @At("HEAD"), remap = false)
    private static void lotmFixes$readScale(ParagonVfxPacket packet, CallbackInfo ci) {
        ScaledGravityVfx.pendingScale = packet.kind() == ScaledGravityVfx.KIND_INCREASE_GRAVITY && packet.mode() > 0
                ? packet.mode() / 100.0F
                : 1.0F;
    }

    @Inject(method = "spawn", at = @At("RETURN"), remap = false)
    private static void lotmFixes$clearScale(ParagonVfxPacket packet, CallbackInfo ci) {
        ScaledGravityVfx.pendingScale = 1.0F;
    }
}
