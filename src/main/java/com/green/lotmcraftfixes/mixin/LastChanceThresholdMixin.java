package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.settings.FixSettings;
import de.jakob.lotm.beyonders.abilities.black_emperor.passives.LastChanceEmperorAbility;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Last Chance's description says it starts below 15% health and wears off back at 50%, but LOTMCraft's
 * code starts it at 10% and ends it 20% higher. This uses the described values. The earlier 20% start that
 * LOTMCraft gives Sequence 2 and stronger is kept.
 */
@Mixin(value = LastChanceEmperorAbility.class, remap = false)
public abstract class LastChanceThresholdMixin {
    @ModifyConstant(method = "tick", constant = @Constant(doubleValue = 0.1), require = 0)
    private double lotmcraftFixes$start(double fraction) {
        return FixSettings.isOn(FixSettings.LAST_CHANCE_THRESHOLDS) ? 0.15 : fraction;
    }

    /** LOTMCraft ends it at min(100%, start + 20%); Math.min is used nowhere else in tick. */
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(DD)D"), require = 0)
    private double lotmcraftFixes$end(double fraction) {
        return FixSettings.isOn(FixSettings.LAST_CHANCE_THRESHOLDS) ? 0.5 : fraction;
    }
}
