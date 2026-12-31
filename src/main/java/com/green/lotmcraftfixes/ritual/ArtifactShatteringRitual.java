package com.green.lotmcraftfixes.ritual;

import com.green.lotmcraftfixes.settings.FixSettings;
import com.green.lotmcraftfixes.client.ScaledGravityVfx;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactData;
import de.jakob.lotm.network.packets.toClient.ParagonVfxPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactItem;
import de.jakob.lotm.beyonders.corruption.characteristic.CorruptedCharacteristics;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItemHandler;
import de.jakob.lotm.beyonders.rituals.RitualResultHandler;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Ritual result "lotmcraft_fixes:shatter_artifact": the sacrificed Sealed Artifact shatters back into the
 * Beyonder Characteristic of its pathway and sequence. A corrupted artifact gives a corrupted characteristic.
 * If no characteristic exists for that pathway and sequence (e.g. Sequence 0), the artifact is returned.
 */
public class ArtifactShatteringRitual implements RitualResultHandler {
    public static final String TYPE = "lotmcraft_fixes:shatter_artifact";
    /** Increase Gravity's zone has a 10-block radius; 30% gives a 3-block ring around the table. */
    private static final int GRAVITY_VISUAL_SCALE_PERCENT = 30;

    @Override
    public void perform(Map<String, Object> params, ServerPlayer player, BlockPos ritualCenter) {
    }

    @Override
    public void perform(Map<String, Object> params, ServerPlayer player, BlockPos ritualCenter, List<ItemStack> sacrifices) {
        if (!HandledOfferings.claim(sacrifices)) return;

        if (!FixSettings.isOn(FixSettings.ARTIFACT_SHATTERING)) {
            // Switched off for this world: hand the artifact back untouched
            for (ItemStack sacrifice : sacrifices) {
                if (sacrifice.getItem() instanceof SealedArtifactItem) give(player, sacrifice.copy());
            }
            AbilityUtil.sendActionBar(player, Component.translatable("ritual.lotmcraft_fixes.artifact_shattering.disabled")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        for (ItemStack sacrifice : sacrifices) {
            if (!(sacrifice.getItem() instanceof SealedArtifactItem)) {
                continue;
            }
            SealedArtifactData data = sacrifice.get(ModDataComponents.SEALED_ARTIFACT_DATA);
            BeyonderCharacteristicItem characteristic = data == null ? null
                    : BeyonderCharacteristicItemHandler.selectCharacteristicOfPathwayAndSequence(data.pathway(), data.sequence());
            if (characteristic == null) {
                give(player, sacrifice.copy());
                AbilityUtil.sendActionBar(player, Component.translatable("ritual.lotmcraft_fixes.artifact_shattering.no_characteristic")
                        .withStyle(ChatFormatting.GRAY));
                return;
            }

            ItemStack result = new ItemStack(characteristic);
            if (CorruptedCharacteristics.isCorrupted(sacrifice)) {
                CorruptedCharacteristics.copy(sacrifice, result);
            }
            give(player, result);
            player.level().playSound((Player) null, ritualCenter, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.0F, 0.6F);
            player.level().playSound((Player) null, ritualCenter, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.6F, 1.4F);
            playGravityVisual(player.serverLevel(), ritualCenter, player.getYRot());
            AbilityUtil.sendActionBar(player, Component.translatable("ritual.lotmcraft_fixes.artifact_shattering.success",
                    result.getHoverName()).withStyle(ChatFormatting.GOLD));
            return;
        }
    }

    /**
     * A smaller copy of Principles Authority's Increase Gravity visual around the table, plus its sound.
     * Only the visual packet is sent; no gravity field is created, so nothing is pulled or slowed.
     */
    private static void playGravityVisual(ServerLevel level, BlockPos table, float yaw) {
        Vec3 center = table.getBottomCenter();
        ParagonVfxPacket packet = new ParagonVfxPacket(ScaledGravityVfx.KIND_INCREASE_GRAVITY, GRAVITY_VISUAL_SCALE_PERCENT,
                -1, -1, center.x, center.y, center.z, 0.0, 0.0, 0.0, yaw, List.of());
        PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 128.0, packet);
        level.playSound(null, table, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.0F, 0.6F);
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}
