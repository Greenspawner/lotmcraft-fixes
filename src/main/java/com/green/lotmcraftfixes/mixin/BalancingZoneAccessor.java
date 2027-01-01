package com.green.lotmcraftfixes.mixin;

import de.jakob.lotm.beyonders.abilities.justiciar.BalancingAbility;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets a Balancing zone end early. Its task keeps running until then and only stops acting once it has expired. */
@Mixin(value = BalancingAbility.BalancingZone.class, remap = false)
public interface BalancingZoneAccessor {
    @Mutable
    @Accessor("expiryTick")
    void lotmcraftFixes$setExpiryTick(long tick);
}
