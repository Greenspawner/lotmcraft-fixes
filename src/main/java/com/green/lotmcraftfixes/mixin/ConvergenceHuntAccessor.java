package com.green.lotmcraftfixes.mixin;

import de.jakob.lotm.addons.beyonderLawOfConvergence.ConvergenceHunt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** How far along a convergence hunt is. */
@Mixin(value = ConvergenceHunt.Hunt.class, remap = false)
public interface ConvergenceHuntAccessor {
    @Accessor("ticks")
    int lotmcraftFixes$ticks();

    @Accessor("inRange")
    int lotmcraftFixes$inRange();

    @Accessor("ranged")
    boolean lotmcraftFixes$ranged();

    @Accessor("rangeSeen")
    boolean lotmcraftFixes$rangeSeen();

    @Accessor("exact")
    boolean lotmcraftFixes$exact();
}
