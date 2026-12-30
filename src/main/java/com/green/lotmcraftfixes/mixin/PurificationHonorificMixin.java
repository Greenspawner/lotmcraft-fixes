package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.ritual.CorruptionPurificationRitual;
import de.jakob.lotm.beyonders.rituals.RitualRecipe;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Locale;

/**
 * LOTMCraft ignores commas and full stops in honorific names, but not semicolons. The Corruption Purification
 * name uses semicolons, and a ritual that doesn't match uses up its offerings, so for that ritual they are optional.
 */
@Mixin(value = RitualRecipe.class, remap = false)
public abstract class PurificationHonorificMixin {

    @Inject(method = "matchesIgnoringSequence", at = @At("HEAD"), cancellable = true, require = 0)
    private void lotmcraftFixes$optionalSemicolons(ItemStack candle, List<ItemStack> sacrifices, List<String> honorificLines,
                                                  CallbackInfoReturnable<Boolean> cir) {
        RitualRecipe self = (RitualRecipe) (Object) this;
        if (self.result() == null || !CorruptionPurificationRitual.TYPE.equals(self.result().type())) return;
        List<String> name = self.honorific().lines();
        if (honorificLines.equals(name) || !lotmcraftFixes$plain(honorificLines).equals(lotmcraftFixes$plain(name))) return;
        cir.setReturnValue(self.matchesIgnoringSequence(candle, sacrifices, name));
    }

    @Unique
    private static List<String> lotmcraftFixes$plain(List<String> lines) {
        return lines.stream().map(s -> s.toLowerCase(Locale.ROOT).replaceAll("[,.;]", "").strip()).toList();
    }
}
