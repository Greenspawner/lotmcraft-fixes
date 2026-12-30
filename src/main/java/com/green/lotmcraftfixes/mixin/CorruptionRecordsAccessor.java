package com.green.lotmcraftfixes.mixin;

import de.jakob.lotm.attachments.CorruptionComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/** Read access to the characteristics a player has taken in. */
@Mixin(value = CorruptionComponent.class, remap = false)
public interface CorruptionRecordsAccessor {
    @Accessor("records")
    List<CorruptionComponent.CharRecord> lotmcraftFixes$records();
}
