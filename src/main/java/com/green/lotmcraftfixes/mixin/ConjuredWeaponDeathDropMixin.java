package com.green.lotmcraftfixes.mixin;

import de.jakob.lotm.beyonders.abilities.red_priest.ConjureAbility;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Collection;

@Mixin(value = ConjureAbility.class, remap = false)
public abstract class ConjuredWeaponDeathDropMixin {

    @Redirect(
            method = "onDroppedLoot",
            at = @At(value = "INVOKE", target = "Ljava/util/Collection;remove(Ljava/lang/Object;)Z")
    )
    private static boolean lotmFixes$removeUsingIterator(Collection<ItemEntity> drops, Object drop) {
        // The target handler removes this through its iterator immediately afterward.
        return false;
    }
}
