package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.ritual.ArtifactShatteringRitual;
import de.jakob.lotm.beyonders.rituals.RitualRecipe;
import de.jakob.lotm.item.ModItems;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * LOTMCraft matches ritual sacrifices by exact item id, but sealed artifacts made at an anvil on a
 * gem, star, bell or chain base are separate items (sealed_artifact_gem and so on). The Artifact
 * Shattering ritual lists only the plain sealed_artifact, so those artifacts matched no ritual and
 * the table consumed them. For that ritual only, any sealed artifact variant counts as the plain one.
 */
@Mixin(value = RitualRecipe.class, remap = false)
public abstract class ShatterRitualVariantsMixin {

    @Inject(method = "matchesIgnoringSequence", at = @At("HEAD"), cancellable = true, require = 0)
    private void lotmcraftFixes$anyArtifactVariant(ItemStack candle, List<ItemStack> sacrifices, List<String> honorificLines,
                                                  CallbackInfoReturnable<Boolean> cir) {
        RitualRecipe self = (RitualRecipe) (Object) this;
        if (self.result() == null || !ArtifactShatteringRitual.TYPE.equals(self.result().type())) return;
        if (sacrifices.size() != 1) return;
        ItemStack offered = sacrifices.get(0);
        if (!lotmcraftFixes$isVariant(offered)) return;
        // Check the recipe again as if the plain sealed artifact had been offered
        ItemStack plain = new ItemStack(ModItems.SEALED_ARTIFACT.get(), offered.getCount());
        cir.setReturnValue(self.matchesIgnoringSequence(candle, List.of(plain), honorificLines));
    }

    @Unique
    private static boolean lotmcraftFixes$isVariant(ItemStack stack) {
        return stack.is(ModItems.SEALED_ARTIFACT_GEM.get()) || stack.is(ModItems.SEALED_ARTIFACT_STAR.get())
                || stack.is(ModItems.SEALED_ARTIFACT_BELL.get()) || stack.is(ModItems.SEALED_ARTIFACT_CHAIN.get());
    }
}
