package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.passives.DisabledPassives;
import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManEvents;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Slice;

/** Flesh Softening is part of the Hanged Man damage code: undo its three reductions when it is switched off. */
@Mixin(value = HangedManEvents.class, priority = 2000, remap = false)
public abstract class FleshSofteningDisableMixin {
    @ModifyConstant(
            method = "onIncomingDamage",
            constant = {@Constant(floatValue = 0.6F), @Constant(floatValue = 0.5F), @Constant(floatValue = 0.85F)},
            slice = @Slice(
                    from = @At(value = "CONSTANT", args = "floatValue=0.6F"),
                    to = @At(value = "INVOKE", target = "Lde/jakob/lotm/beyonders/abilities/hanged_man/FleshCloakAbility;isCloaked(Lnet/minecraft/world/entity/LivingEntity;)Z")),
            require = 0
    )
    private static float lotmcraftFixes$notIfDisabled(float factor, LivingIncomingDamageEvent event) {
        return DisabledPassives.isDisabled(event.getEntity(), "flesh_softening_ability") ? 1.0F : factor;
    }
}
