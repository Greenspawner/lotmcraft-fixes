package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.passives.DisabledPassives;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.jakob.lotm.beyonders.abilities.hermit.passives.CombatPryingAbility;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Combat Prying's insight, damage, dodge, stance and parry effects stop when it is switched off. */
@Mixin(value = CombatPryingAbility.class, remap = false)
public class CombatPryingDisableMixin {
    @ModifyReturnValue(method = "scholar", at = @At("RETURN"), require = 0)
    private static boolean lotmcraftFixes$notIfDisabled(boolean scholar, LivingEntity entity) {
        return scholar && !DisabledPassives.isDisabled(entity, "combat_prying_ability");
    }
}
