package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.settings.FixSettings;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import de.jakob.lotm.beyonders.abilities.sun.SolarAuraAbility;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The Sun auras (Solar Oath, Purification Halo, Praise the Sun) give everyone in range, allies included, the
 * Purification effect every half second. On an ally that wears down their sealed artifacts and switches on every
 * evil-pathway mechanic that checks for Purification. With the fix, allies are left out of the purification
 * (they still get the aura's ally buffs and morale); the caster and everyone else are purified as before.
 */
@Mixin(value = SolarAuraAbility.class, remap = false)
public abstract class SolarAuraAllyPurifyMixin {
    @WrapWithCondition(method = "tick", at = @At(value = "INVOKE",
            target = "Lde/jakob/lotm/beyonders/abilities/sun/SunPurity;purify(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/LivingEntity;I)V"),
            require = 0)
    private boolean lotmcraftFixes$skipAllies(LivingEntity target, LivingEntity caster, int ticks) {
        if (target == caster || !FixSettings.isOn(FixSettings.SOLAR_AURA_ALLIES)) return true;
        return !AllyUtil.areAllies(caster, target);
    }
}
