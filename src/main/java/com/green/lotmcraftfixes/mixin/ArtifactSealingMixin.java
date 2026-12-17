package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.settings.FixSettings;
import de.jakob.lotm.beyonders.abilities.common.ArtifactSealingAbility;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Artifact Sealing normally seals a held item for 60 * (10 - sequence) seconds (SEALED_UNTIL). Once that
 * runs out the characteristic is free again and decays into a Sealed Artifact.
 *
 * When a Door or Paragon Beyonder seals a Beyonder Characteristic, this strips SEALED_UNTIL right after the
 * seal is applied. LotMCraft treats SEALED_ARTIFACT_SEALED without SEALED_UNTIL as sealed forever, so the
 * characteristic never decays. Using the ability on it again still unseals it.
 */
@Mixin(value = ArtifactSealingAbility.class, remap = false)
public abstract class ArtifactSealingMixin {

    @Inject(method = "onAbilityUse", at = @At("TAIL"), remap = false)
    private void lotmFixes$permanentCharacteristicSeal(Level level, LivingEntity entity, CallbackInfo ci) {
        if (!FixSettings.isOn(FixSettings.PERMANENT_SEALS)) return;
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) {
            return;
        }
        String pathway = BeyonderData.getPathway(player, true);
        if (!"door".equals(pathway) && !"paragon".equals(pathway)) {
            return;
        }

        // Same hand order the ability uses; it seals the first sealed artifact or characteristic it finds.
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = player.getItemInHand(hand);
            if (held.getItem() instanceof BeyonderCharacteristicItem) {
                boolean justSealed = held.getOrDefault(ModDataComponents.SEALED_ARTIFACT_SEALED, false)
                        && held.has(ModDataComponents.SEALED_UNTIL);
                if (justSealed) {
                    held.remove(ModDataComponents.SEALED_UNTIL);
                    AbilityUtil.sendActionBar(player,
                            Component.translatable("ability.lotmcraft_fixes.artifact_sealing.permanent").withColor(12560383));
                }
                return;
            }
            if (!held.isEmpty() && held.has(ModDataComponents.SEALED_ARTIFACT_DATA)) {
                return; // the ability acted on a sealed artifact in this hand; leave its timed seal alone
            }
        }
    }
}
