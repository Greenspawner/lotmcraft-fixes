package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.settings.FixSettings;
import de.jakob.lotm.item.ModItems;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * LOTMCraft's ability projectiles (paper daggers, spears, fireballs, water bolts, wind blades)
 * use the Fool card as their placeholder pickup item, so a stuck one hands players a Fool card.
 * Give nothing instead: no item when walked over and no item dropped.
 */
@Mixin(value = AbstractArrow.class, remap = false)
public abstract class FoolCardPickupMixin {

    @Inject(method = "getPickupItem", at = @At("RETURN"), cancellable = true)
    private void lotmFixes$noFoolCard(CallbackInfoReturnable<ItemStack> cir) {
        if (!FixSettings.isOn(FixSettings.FOOL_CARD_DROPS)) return;
        if (cir.getReturnValue().is(ModItems.FOOL_Card.get())) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
}
