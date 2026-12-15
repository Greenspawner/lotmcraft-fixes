package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.limit.RecipeAwareLimit;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.jakob.lotm.events.BeyonderEventHandler;
import de.jakob.lotm.item.PotionIngredient;
import de.jakob.lotm.util.playerMap.PlayerMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Opening a chest, barrel or other container: see {@link RecipeAwareLimit}. */
@Mixin(value = BeyonderEventHandler.class, remap = false)
public abstract class SequenceLimitContainerMixin {

    @WrapOperation(method = "lambda$onContainerOpen$2", require = 0,
            at = @At(value = "INVOKE", target = "Lde/jakob/lotm/item/PotionIngredient;getPathways()[Ljava/lang/String;"))
    private static String[] lotmFixes$recipeAwarePathways(PotionIngredient ingredient, Operation<String[]> original) {
        return RecipeAwareLimit.pathwaysForLimit(ingredient, original.call(ingredient));
    }

    @WrapOperation(method = "lambda$onContainerOpen$2", require = 0,
            at = @At(value = "INVOKE", target = "Lde/jakob/lotm/util/playerMap/PlayerMap;check(Ljava/lang/String;I)Z"))
    private static boolean lotmFixes$denyMarker(PlayerMap map, String pathway, int sequence, Operation<Boolean> original) {
        if (RecipeAwareLimit.DENY.equals(pathway)) return false;
        return original.call(map, pathway, sequence);
    }
}
