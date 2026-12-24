package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.passives.DisabledPassives;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.jakob.lotm.beyonders.abilities.hermit.high.AllFormulasAbility;
import de.jakob.lotm.beyonders.abilities.hermit.high.KnowledgeEmperorAbility;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** All Formulas and Knowledge Emperor only checked for a Hermit of their sequence. */
@Mixin(value = {AllFormulasAbility.class, KnowledgeEmperorAbility.class}, priority = 2000, remap = false)
public abstract class HermitPassivesDisableMixin {
    @WrapOperation(method = {"onUse", "onTarget"}, at = @At(value = "INVOKE", target = "Lde/jakob/lotm/beyonders/abilities/hermit/HermitUtil;atLeast(Lnet/minecraft/world/entity/LivingEntity;I)Z"), require = 0)
    private static boolean lotmcraftFixes$notIfDisabled(LivingEntity entity, int sequence, Operation<Boolean> original) {
        // onUse asks for Sequence 0 (All Formulas), onTarget for Sequence 1 (Knowledge Emperor)
        String id = sequence == 0 ? "all_formulas_ability" : "knowledge_emperor_ability";
        return !DisabledPassives.isDisabled(entity, id) && original.call(entity, sequence);
    }
}
