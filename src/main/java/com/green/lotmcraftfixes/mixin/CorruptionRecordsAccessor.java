package com.green.lotmcraftfixes.mixin;

import de.jakob.lotm.attachments.CorruptionComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/** The characteristics a player took in from other pathways, with the corruption each one locks in place. */
@Mixin(value = CorruptionComponent.class, remap = false)
public interface CorruptionRecordsAccessor {
    @Accessor("records")
    List<CorruptionComponent.CharRecord> lotmcraftFixes$records();
}
