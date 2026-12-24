package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.passives.DisabledPassives;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import de.jakob.lotm.beyonders.abilities.abyss.passives.DevilBloodlines.DevilBloodlineAbilites.ShadowShifter.BloodlineShadowShiftAbility;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

/** Shadow Shift only checked the bloodline and sequence. */
@Mixin(value = BloodlineShadowShiftAbility.class, priority = 2000, remap = false)
public abstract class ShadowShiftDisableMixin {
    @WrapMethod(method = "tryShadowShift", require = 0)
    private static void lotmcraftFixes$notIfDisabled(ServerLevel level, LivingEntity entity, Operation<Void> original) {
        if (!DisabledPassives.isDisabled(entity, "bloodline_shadowshift_ability")) original.call(level, entity);
    }
}
