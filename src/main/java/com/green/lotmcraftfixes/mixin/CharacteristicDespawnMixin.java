package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.settings.FixSettings;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BeyonderCharacteristicItem.class, remap = false)
public class CharacteristicDespawnMixin {

    private static final String SEEN_TAG = "lotmfixes_char_timer";

    @Inject(method = "onEntityItemUpdate", at = @At("HEAD"), cancellable = true, remap = false)
    private void lotmFixes$allowDespawn(ItemStack stack, ItemEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (!FixSettings.isOn(FixSettings.CHARACTERISTIC_DESPAWN)) return; // LOTMCraft's original: never despawns
        // Keep them immune to fire, lava and explosions
        entity.setInvulnerable(true);

        // Start a normal (extended) despawn timer once per item
        if (!entity.level().isClientSide && !entity.getTags().contains(SEEN_TAG)) {
            entity.addTag(SEEN_TAG);
            entity.setExtendedLifetime();
        }

        // Skip the original method, which set an unlimited lifetime
        cir.setReturnValue(false);
    }
}