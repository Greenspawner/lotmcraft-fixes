package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.stacking.StackPrompt;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Right-clicking a characteristic opens a confirmation popup instead of consuming it straight away. */
@Mixin(value = BeyonderCharacteristicItem.class, remap = false)
public abstract class StackPromptMixin {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true, require = 0)
    private void lotmcraftFixes$askFirst(Level level, Player player, InteractionHand hand,
                                         CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        if (player instanceof ServerPlayer serverPlayer
                && StackPrompt.intercept(serverPlayer, hand, (BeyonderCharacteristicItem) (Object) this)) {
            cir.setReturnValue(InteractionResultHolder.fail(player.getItemInHand(hand)));
        }
    }
}
