package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.settings.FixSettings;
import de.jakob.lotm.beyonders.abilities.red_priest.FireArmorAbility;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Fire Armor's description says each blocked hit costs 2% of your spirituality, but LOTMCraft divides
 * your current spirituality by 2 (taking half of it). This divides by 50 instead, i.e. 2% of your current
 * spirituality, matching how its 10% start-up cost is taken.
 */
@Mixin(value = FireArmorAbility.class, remap = false)
public abstract class FireArmorCostMixin {
    @ModifyConstant(method = "negateDamage", constant = @Constant(floatValue = 2.0F), require = 0)
    private static float lotmcraftFixes$twoPercent(float divisor) {
        return FixSettings.isOn(FixSettings.FIRE_ARMOR_COST) ? 50.0F : divisor;
    }
}
