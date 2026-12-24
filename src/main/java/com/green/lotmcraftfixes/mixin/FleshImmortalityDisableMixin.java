package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.passives.DisabledPassives;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import de.jakob.lotm.beyonders.abilities.hanged_man.passives.FleshBloodImmortalityAbility;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

/** No rebuilding from nearby flesh when Flesh and Blood Immortality is switched off. */
@Mixin(value = FleshBloodImmortalityAbility.class, priority = 2000, remap = false)
public abstract class FleshImmortalityDisableMixin {
    @WrapMethod(method = "tryRebuild", require = 0)
    private static boolean lotmcraftFixes$notIfDisabled(ServerLevel level, LivingEntity entity, DamageSource source, Operation<Boolean> original) {
        return !DisabledPassives.isDisabled(entity, "flesh_blood_immortality_ability") && original.call(level, entity, source);
    }
}
