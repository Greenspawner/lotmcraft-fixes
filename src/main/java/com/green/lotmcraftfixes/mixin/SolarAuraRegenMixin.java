package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.settings.FixSettings;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.jakob.lotm.beyonders.abilities.sun.SolarAuraAbility;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The Sun auras (Solar Oath, Purification Halo, Praise the Sun) re-apply their buffs every 10 ticks with a
 * 40-tick duration. Regeneration only heals when its remaining duration is a multiple of 50 >> level
 * (25 ticks for Regeneration II, 50 for Regeneration I), so a duration that keeps resetting to 40 and never
 * drops below 31 never heals.
 *
 * (Regeneration III, as in Praise the Sun, heals every 12 ticks and still lands on 36, so it already works.)
 * With the fix, Regeneration I and II the wearer already has at the same level is left to count down, and is only
 * topped up when it is nearly out, by a whole number of healing intervals so it keeps its healing rhythm.
 */
@Mixin(value = SolarAuraAbility.class, remap = false)
public abstract class SolarAuraRegenMixin {
    private static final int TOP_UP_BELOW = 20;
    private static final int MIN_LENGTH = 40;

    /** Does a duration that keeps resetting to 40 (so runs 40 down to 31) still pass a healing tick? */
    private static boolean healsAnyway(int interval) {
        if (interval <= 0) return true;
        for (int d = 31; d <= 40; d++) if (d % interval == 0) return true;
        return false;
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z"),
            require = 0)
    private boolean lotmcraftFixes$regenTopUp(LivingEntity entity, MobEffectInstance effect, Operation<Boolean> original) {
        if (!effect.is(MobEffects.REGENERATION) || !FixSettings.isOn(FixSettings.SOLAR_AURA_REGEN)) {
            return original.call(entity, effect);
        }
        int interval = 50 >> effect.getAmplifier();
        if (healsAnyway(interval)) {
            // Regeneration III and up already heal under the aura's timing (Praise the Sun); leave them as they are
            return original.call(entity, effect);
        }
        MobEffectInstance current = entity.getEffect(MobEffects.REGENERATION);
        if (current == null || current.getAmplifier() != effect.getAmplifier() || current.isInfiniteDuration()) {
            return original.call(entity, effect);
        }
        if (current.getDuration() > TOP_UP_BELOW) return false;

        int extra = interval <= 0 ? MIN_LENGTH : interval * (int) Math.ceil((double) MIN_LENGTH / interval);
        return original.call(entity, new MobEffectInstance(effect.getEffect(), current.getDuration() + extra,
                effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon()));
    }
}
