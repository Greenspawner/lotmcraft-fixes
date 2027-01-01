package com.green.lotmcraftfixes.mixin;

import de.jakob.lotm.addons.beyonderLawOfConvergence.CharacteristicTracker;
import de.jakob.lotm.addons.beyonderLawOfConvergence.ConvergenceHunt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;
import java.util.UUID;

/** The convergence hunts that are going on, by player. */
@Mixin(value = CharacteristicTracker.class, remap = false)
public interface CharacteristicTrackerAccessor {
    @Accessor("hunts")
    Map<UUID, ConvergenceHunt.Hunt> lotmcraftFixes$hunts();
}
