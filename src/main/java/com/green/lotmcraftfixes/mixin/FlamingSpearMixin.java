package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.settings.FixSettings;
import de.jakob.lotm.entity.custom.projectiles.FlamingSpearProjectileEntity;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FlamingSpearProjectileEntity.class, remap = false)
public abstract class FlamingSpearMixin {

    @Shadow @Final private LivingEntity owner;
    @Shadow public abstract boolean isRide();
    @Shadow public abstract void setRide(boolean ride);

    // Becomes true once the rider has released shift while riding
    @Unique
    private boolean lotmFixes$canDismount = false;

    @Inject(method = "tick", at = @At("HEAD"))
    private void lotmFixes$allowDismount(CallbackInfo ci) {
        if (!FixSettings.isOn(FixSettings.SPEAR_DISMOUNT)) return;
        if (this.owner == null || this.owner.level().isClientSide || !this.isRide()) return;

        boolean riding = this.owner.getVehicle() == (Object) this;
        if (riding) {
            if (!this.owner.isShiftKeyDown()) {
                this.lotmFixes$canDismount = true;
            }
        } else if (this.lotmFixes$canDismount) {
            // Player got off: stop forcing them back on
            this.setRide(false);
            this.owner.removeEffect(MobEffects.INVISIBILITY);
        }
    }
}