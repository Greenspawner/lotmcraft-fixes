package com.green.lotmcraftfixes.mixin;

import de.jakob.lotm.beyonders.acting.ActingHandler;
import de.jakob.lotm.beyonders.rituals.RitualManager;
import de.jakob.lotm.beyonders.rituals.RitualRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Map;

/**
 * Fires the "complete_ritual" acting event when a ritual succeeds at the Ritualistic Table
 * (at the point LOTMCraft records the ritual as learned; failed rituals and backlash don't count).
 */
@Mixin(value = RitualManager.class, remap = false)
public abstract class RitualCompleteActingMixin {
    @Inject(method = "attemptRitual", at = @At(value = "INVOKE",
            target = "Lde/jakob/lotm/beyonders/abilities/hermit/passives/QuickRitualsAbility;onRitualCompleted(Lnet/minecraft/server/level/ServerPlayer;)V"),
            require = 0)
    private static void lotmcraftFixes$ritualActing(Map.Entry<ResourceLocation, RitualRecipe> entry, ServerPlayer player, BlockPos tablePos,
                                                    List<ItemStack> sacrifices, CallbackInfo ci) {
        ActingHandler.onActingEvent(player, "complete_ritual");
    }
}
