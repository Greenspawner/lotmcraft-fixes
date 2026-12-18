package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.settings.FixSettings;
import de.jakob.lotm.beyonders.abilities.black_emperor.passives.LastChanceEmperorAbility;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Last Chance's description says it starts below 15% health and wears off back at 50%, but LOTMCraft's
 * code starts it at 10% and ends it at 30%. This uses the described values.
 */
@Mixin(value = LastChanceEmperorAbility.class, remap = false)
public abstract class LastChanceThresholdMixin {
    @ModifyConstant(method = "tick", constant = @Constant(doubleValue = 0.1), require = 0)
    private double lotmcraftFixes$start(double fraction) {
        return FixSettings.isOn(FixSettings.LAST_CHANCE_THRESHOLDS) ? 0.15 : fraction;
    }

    @ModifyConstant(method = "tick", constant = @Constant(doubleValue = 0.3), require = 0)
    private double lotmcraftFixes$end(double fraction) {
        return FixSettings.isOn(FixSettings.LAST_CHANCE_THRESHOLDS) ? 0.5 : fraction;
    }
}
