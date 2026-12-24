package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.passives.DisabledPassives;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.StormIncarnationAbility;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

/** Storm Incarnation stops tripling ranges when it is switched off. */
@Mixin(value = StormIncarnationAbility.class, priority = 2000, remap = false)
public abstract class StormIncarnationDisableMixin {
    @WrapMethod(method = "active", require = 0)
    private static boolean lotmcraftFixes$notIfDisabled(LivingEntity entity, Operation<Boolean> original) {
        return !DisabledPassives.isDisabled(entity, "storm_incarnation_ability") && original.call(entity);
    }
}
