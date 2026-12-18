package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.lock.UniquenessSefirotLock;
import de.jakob.lotm.beyonders.sefirah.SefirahHandler;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** LOTMCraft's pathway check leaves a locked Sefirot with its holder (see UniquenessSefirotLock). */
@Mixin(value = SefirahHandler.class, remap = false)
public abstract class SefirotValidateLockMixin {
    @Inject(method = "validateSefirot", at = @At("HEAD"), cancellable = true, require = 0)
    private static void lotmcraftFixes$keepLocked(ServerPlayer player, CallbackInfoReturnable<Boolean> cir) {
        if (UniquenessSefirotLock.isSefirotLocked(player, SefirahHandler.getClaimedSefirot(player))) {
            cir.setReturnValue(false);
        }
    }
}
