package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.passives.DisabledPassives;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.jakob.lotm.beyonders.abilities.visionary.passives.MetaAwarenessAbility;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Meta Awareness stops turning chat mentions and divinations into prayers when it is switched off. */
@Mixin(value = MetaAwarenessAbility.class, remap = false)
public class MetaAwarenessDisableMixin {
    @ModifyReturnValue(method = "hasMetaAwareness", at = @At("RETURN"), require = 0)
    private static boolean lotmcraftFixes$notIfDisabled(boolean has, ServerPlayer player) {
        return has && !DisabledPassives.isDisabled(player, "meta_awareness_ability");
    }
}
