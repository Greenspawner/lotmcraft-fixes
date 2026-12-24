package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.passives.DisabledPassives;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.jakob.lotm.beyonders.abilities.black_emperor.passives.ResurrectionAuthorityAbility;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** No return to the mausoleum when Resurrection Authority is switched off. */
@Mixin(value = ResurrectionAuthorityAbility.class, priority = 2000, remap = false)
public abstract class ResurrectionAuthorityDisableMixin {
    @WrapOperation(method = "onDeath", at = @At(value = "INVOKE", target = "Lde/jakob/lotm/beyonders/abilities/black_emperor/handlers/AuthoritySupport;atCrown(Lnet/minecraft/world/entity/LivingEntity;)Z"), require = 0)
    private static boolean lotmcraftFixes$notIfDisabled(LivingEntity entity, Operation<Boolean> original) {
        return !DisabledPassives.isDisabled(entity, "resurrection_authority_ability") && original.call(entity);
    }
}
