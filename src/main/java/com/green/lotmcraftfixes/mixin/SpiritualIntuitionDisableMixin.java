package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.passives.DisabledPassives;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.jakob.lotm.beyonders.abilities.hermit.passives.SpiritualIntuitionAbility;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Spiritual Intuition stops warning about abilities aimed at you when it is switched off. */
@Mixin(value = SpiritualIntuitionAbility.class, remap = false)
public class SpiritualIntuitionDisableMixin {
    @WrapOperation(
            method = "onAbilityUse",
            at = @At(value = "INVOKE", target = "Lde/jakob/lotm/beyonders/abilities/hermit/HermitUtil;atLeast(Lnet/minecraft/world/entity/LivingEntity;I)Z"),
            require = 0
    )
    private static boolean lotmcraftFixes$notIfDisabled(LivingEntity entity, int sequence, Operation<Boolean> original) {
        return original.call(entity, sequence) && !DisabledPassives.isDisabled(entity, "spiritual_intuition_ability");
    }
}
