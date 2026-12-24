package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.passives.DisabledPassives;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import de.jakob.lotm.beyonders.abilities.hanged_man.passives.ShadowSubstituteAbility;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

/** The shadow stops taking blows, and keeps its charges, when Shadow Substitute is switched off. */
@Mixin(value = ShadowSubstituteAbility.class, priority = 2000, remap = false)
public abstract class ShadowSubstituteDisableMixin {
    @WrapMethod(method = "substitute", require = 0)
    private static boolean lotmcraftFixes$notIfDisabled(ServerLevel level, LivingEntity entity, float amount, Operation<Boolean> original) {
        return !DisabledPassives.isDisabled(entity, "shadow_substitute_ability") && original.call(level, entity, amount);
    }
}
