package com.green.lotmcraftfixes.ritual;

import com.green.lotmcraftfixes.mixin.CorruptionRecordsAccessor;
import com.green.lotmcraftfixes.settings.FixSettings;
import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.characteristic.PathwayConflicts;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItemHandler;
import de.jakob.lotm.beyonders.rituals.RitualResultHandler;
import de.jakob.lotm.rewards.CosmeticWardrobe;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Ritual result "lotmcraft_fixes:purify_corruption": removes all corruption from the Beyonder performing it,
 * both the meter and every tier.
 *
 * Corruption that is locked in place comes from characteristics that conflict with the player's pathway, and
 * would return while they are held. Those are expelled and handed back, like LOTMCraft's own Sun purification does.
 *
 * If there is nothing to purify, the offerings are returned.
 */
public class CorruptionPurificationRitual implements RitualResultHandler {
    public static final String TYPE = "lotmcraft_fixes:purify_corruption";

    /** LOTMCraft's own light show at the table lasts 120 ticks and would hide the effect, so it waits for that to fade. */
    private static final int EFFECT_DELAY = 110;

    /**
     * Offerings already handled. Ritualistic Magic Master can repeat a finished ritual with the same offerings,
     * which must not hand them back a second time. Item stacks compare by identity, so equal lists are the same offering.
     */
    private static final Map<List<ItemStack>, Boolean> HANDLED = new WeakHashMap<>();

    @Override
    public void perform(Map<String, Object> params, ServerPlayer player, BlockPos ritualCenter) {
    }

    @Override
    public void perform(Map<String, Object> params, ServerPlayer player, BlockPos ritualCenter, List<ItemStack> sacrifices) {
        if (HANDLED.put(sacrifices, Boolean.TRUE) != null) return;

        if (!FixSettings.isOn(FixSettings.CORRUPTION_PURIFICATION)) {
            refund(player, sacrifices, "disabled");
            return;
        }
        if (!BeyonderData.isBeyonder(player)) {
            refund(player, sacrifices, "not_beyonder");
            return;
        }
        CorruptionComponent corruption = CorruptionManager.get(player);
        if (!isCorrupted(corruption)) {
            refund(player, sacrifices, "nothing");
            return;
        }

        List<ItemStack> expelled = purify(player, corruption);
        expelled.forEach(stack -> give(player, stack));

        ServerLevel level = player.serverLevel();
        ServerScheduler.scheduleDelayed(EFFECT_DELAY, () -> {
            if (canShowOn(player, level)) playEffects(level, player);
        });
        AbilityUtil.sendActionBar(player, message(expelled.isEmpty() ? "success" : "success_expelled").withStyle(ChatFormatting.GOLD));
    }

    /**
     * LOTMCraft's own Sun effects, only for show: a small Holy Light beam, then the Sun Halo with the rising
     * rings of the Sun blessing. The halo would stay forever, so it is taken away after about 3 seconds.
     */
    private static void playEffects(ServerLevel level, ServerPlayer player) {
        FxHandler.play(level, "holy_light", player.position(), 0.6);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.3F);
        ServerScheduler.scheduleDelayed(12, () -> {
            if (!canShowOn(player, level) || CosmeticWardrobe.hidesSunHalo(player)) return;
            UUID halo = FxHandler.playOnEntity(level, "sun_halo", player, 0.3, 0.5);
            ServerScheduler.scheduleDelayed(56, () -> FxHandler.cancelOnEntity(level, halo));
        });
        ServerScheduler.scheduleDelayed(16, () -> {
            if (canShowOn(player, level)) FxHandler.playOnBody(level, "sun_blessing", player);
        });
    }

    private static boolean canShowOn(ServerPlayer player, ServerLevel level) {
        return player.isAlive() && !player.hasDisconnected() && player.level() == level;
    }

    private static boolean isCorrupted(CorruptionComponent corruption) {
        return !corruption.getPermanent().isEmpty() || corruption.getMeterValue() > 0 || corruption.hasNonAdj()
                || corruption.adjChars().keySet().stream().anyMatch(key -> corruption.hasLockingRecord(key.substring(0, key.indexOf(':'))));
    }

    /** Removes all corruption and returns the conflicting characteristics that were expelled. */
    private static List<ItemStack> purify(ServerPlayer player, CorruptionComponent corruption) {
        List<ItemStack> expelled = new ArrayList<>();

        // Characteristics of the player's other pathways that hold corruption in place
        for (CorruptionComponent.CharRecord record; (record = nextLockingRecord(corruption)) != null; ) {
            corruption.removeRecord(record);
            addCharacteristic(expelled, record.pathway(), record.charSeq());
        }

        // Characteristics of a non-neighbouring pathway
        if (corruption.hasNonAdj()) {
            int[] stacks = corruption.getNonAdjStacks();
            for (int sequence = 0; sequence < stacks.length; sequence++) {
                for (int i = 0; i < stacks[sequence]; i++) {
                    addCharacteristic(expelled, corruption.getNonAdjPathway(), sequence);
                }
            }
            PathwayConflicts.wipeNonAdjacent(player);
        }

        for (String pathway : new ArrayList<>(corruption.getPermanent().keySet())) {
            CorruptionManager.removePermanent(player, pathway);
        }
        CorruptionManager.resetMeter(player); // also tells the player's client
        BeyonderData.playerMap.syncNonAdjCharacteristics(player);
        return expelled;
    }

    /** Like CorruptionComponent.peekLockingRecord, which skips the Sun pathway. */
    private static CorruptionComponent.CharRecord nextLockingRecord(CorruptionComponent corruption) {
        CorruptionComponent.CharRecord record = corruption.peekLockingRecord();
        if (record != null || !corruption.hasLockingRecord("sun")) return record;
        return ((CorruptionRecordsAccessor) corruption).lotmcraftFixes$records().stream()
                .filter(r -> r.pathway().equals("sun") && (r.lock() > 0 || r.pct() > 0)).findFirst().orElse(null);
    }

    private static void addCharacteristic(List<ItemStack> out, String pathway, int sequence) {
        BeyonderCharacteristicItem item = BeyonderCharacteristicItemHandler.selectCharacteristicOfPathwayAndSequence(pathway, sequence);
        if (item != null) out.add(new ItemStack(item));
    }

    private static void refund(ServerPlayer player, List<ItemStack> sacrifices, String reason) {
        give(player, new ItemStack(Items.YELLOW_CANDLE));
        for (ItemStack sacrifice : sacrifices) give(player, sacrifice.copy());
        AbilityUtil.sendActionBar(player, message(reason).withStyle(ChatFormatting.GRAY));
    }

    private static MutableComponent message(String key) {
        return Component.translatable("ritual.lotmcraft_fixes.corruption_purification." + key);
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}
