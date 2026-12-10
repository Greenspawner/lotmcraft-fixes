package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.client.ScaledGravityVfx;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Principles Authority's Increase Gravity visual draws a 10-block zone. When the server asked for a scaled
 * copy, shrink everything it draws around its centre. Visual only: no gravity field exists for these.
 */
@Mixin(targets = "de.jakob.lotm.rendering.paragon.VfxMagic$Ingrav", remap = false)
public abstract class IngravVfxMixin {

    @Unique
    private float lotmFixes$scale = 1.0F;

    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    private void lotmFixes$takeScale(long start, Vec3 pos, CallbackInfo ci) {
        this.lotmFixes$scale = ScaledGravityVfx.pendingScale;
    }

    @ModifyExpressionValue(
            method = {"renderAlpha", "renderAdd"},
            at = @At(value = "INVOKE",
                    target = "Lde/jakob/lotm/rendering/paragon/VfxCtx;begin(Lnet/minecraft/world/phys/Vec3;)Lorg/joml/Matrix4f;"),
            remap = false)
    private Matrix4f lotmFixes$shrink(Matrix4f matrix) {
        // begin() pushed a fresh pose for this effect, so scaling it does not leak into anything else.
        return this.lotmFixes$scale == 1.0F ? matrix : matrix.scale(this.lotmFixes$scale);
    }
}
