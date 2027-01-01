package com.green.lotmcraftfixes.ritual;

import com.green.lotmcraftfixes.mixin.CorruptionRecordsAccessor;
import com.green.lotmcraftfixes.settings.FixSettings;
import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectRegistry;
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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Ritual result "lotmcraft_fixes:purify_corruption": removes the corruption of the Beyonder performing it,
 * both the meter and every tier.
 *
 * Corruption caused by characteristics of a foreign pathway is only lowered to Minor, the lowest tier: the
 * player keeps those characteristics, and some of the corruption that comes with them.
 *
 * If there is nothing the ritual can purify, the offerings are returned.
 */
public class CorruptionPurificationRitual implements RitualResultHandler {
    public static final String TYPE = "lotmcraft_fixes:purify_corruption";

    /** LOTMCraft's own light show at the table lasts 120 ticks and would hide the effect, so it waits for that to fade. */
    private static final int EFFECT_DELAY = 110;

    @Override
    public void perform(Map<String, Object> params, ServerPlayer player, BlockPos ritualCenter) {
    }

    @Override
    public void perform(Map<String, Object> params, ServerPlayer player, BlockPos ritualCenter, List<ItemStack> sacrifices) {
        if (!HandledOfferings.claim(sacrifices)) return;

        if (!FixSettings.isOn(FixSettings.CORRUPTION_PURIFICATION)) {
            refund(player, sacrifices, "disabled");
            return;
        }
        if (!BeyonderData.isBeyonder(player)) {
            refund(player, sacrifices, "not_beyonder");
            return;
        }
        CorruptionComponent corruption = CorruptionManager.get(player);
        Map<String, CorruptionTier> purified = purifiedTiers(corruption);
        boolean foreign = !corruption.getPermanentPoints().isEmpty();
        boolean lowered = lowerLocks(corruption);
        if (purified.isEmpty() && !lowered && corruption.getRawTemporary().isEmpty()) {
            refund(player, sacrifices, foreign ? "only_foreign" : "nothing");
            return;
        }

        purified.forEach((pathway, tier) -> {
            corruption.setTier(pathway, tier);
            CorruptionEffectRegistry.onTierChanged(player, pathway, tier);
        });
        CorruptionManager.resetMeter(player); // also tells the player's client

        ServerLevel level = player.serverLevel();
        ServerScheduler.scheduleDelayed(EFFECT_DELAY, () -> {
            if (canShowOn(player, level)) playEffects(level, player);
        });
        AbilityUtil.sendActionBar(player, message(foreign ? "success_foreign" : "success").withStyle(ChatFormatting.GOLD));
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

    /**
     * The tiers the ritual changes, with what is left of each: Minor for a pathway whose corruption is caused by
     * characteristics the player holds, which LOTMCraft counts as 100 or more permanent points, otherwise nothing.
     */
    private static Map<String, CorruptionTier> purifiedTiers(CorruptionComponent corruption) {
        Map<String, Float> foreign = corruption.getPermanentPoints();
        Map<String, CorruptionTier> result = new LinkedHashMap<>();
        corruption.getPermanent().forEach((pathway, tier) -> {
            CorruptionTier kept = foreign.getOrDefault(pathway, 0F) >= 100 ? CorruptionTier.MINOR : CorruptionTier.NONE;
            if (tier.isAbove(kept)) result.put(pathway, kept);
        });
        return result;
    }

    /**
     * Foreign characteristics lock their corruption at a tier. Without lowering that too, the difference would
     * show up as a full corruption meter and bring the old tier back.
     */
    private static boolean lowerLocks(CorruptionComponent corruption) {
        int minor = CorruptionTier.MINOR.level();
        boolean changed = false;
        if (corruption.getNonAdjFloor() > minor) {
            corruption.setNonAdjFloor(minor);
            changed = true;
        }
        List<CorruptionComponent.CharRecord> records = ((CorruptionRecordsAccessor) corruption).lotmcraftFixes$records();
        for (int i = 0; i < records.size(); i++) {
            CorruptionComponent.CharRecord r = records.get(i);
            if (r.lock() <= minor) continue;
            records.set(i, new CorruptionComponent.CharRecord(r.pathway(), r.charSeq(), r.count(), r.eatenAt(), r.kind(), r.pct(), minor));
            changed = true;
        }
        return changed;
    }

    private static void refund(ServerPlayer player, List<ItemStack> sacrifices, String reason) {
        // Recited with Nature Interaction, the ritual uses no candle or offerings
        if (!sacrifices.isEmpty()) give(player, new ItemStack(Items.YELLOW_CANDLE));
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
