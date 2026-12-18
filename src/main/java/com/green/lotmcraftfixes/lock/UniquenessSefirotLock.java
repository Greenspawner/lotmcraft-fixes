package com.green.lotmcraftfixes.lock;

import com.green.lotmcraftfixes.LotmcraftFixes;
import com.green.lotmcraftfixes.settings.FixSettings;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SefirotData;
import de.jakob.lotm.attachments.UniquenessComponent;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * "Lock uniqueness and sefirot": LOTMCraft takes a player's Uniqueness away whenever they die, and takes
 * their Sefirot away once a death regresses them out of its pathway (or out of being a Beyonder).
 *
 * With the switch on, the player's Uniqueness and Sefirot are written down as they die (before LOTMCraft's
 * own death handling), carried over to the respawned player, and given back once they're alive again.
 * While a Sefirot is locked, LOTMCraft's pathway check doesn't take it away (SefirotValidateLockMixin).
 * The lock on a Sefirot ends when the player gives it up or claims a different one.
 */
@EventBusSubscriber(modid = LotmcraftFixes.MODID)
public final class UniquenessSefirotLock {
    private UniquenessSefirotLock() {}

    /** Snapshot taken at death, waiting to be given back. */
    public static final String PENDING = "lotmcraft_fixes_lock_pending";
    /** The Sefirot this player has locked; LOTMCraft's pathway check leaves it alone. */
    public static final String LOCKED_SEFIROT = "lotmcraft_fixes_locked_sefirot";

    /** Is this player's current Sefirot locked to them? */
    public static boolean isSefirotLocked(ServerPlayer player, String claimed) {
        if (!FixSettings.isOn(FixSettings.LOCK_UNIQUENESS_SEFIROT) || claimed == null || claimed.isEmpty()) return false;
        return claimed.equals(player.getPersistentData().getString(LOCKED_SEFIROT));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!FixSettings.isOn(FixSettings.LOCK_UNIQUENESS_SEFIROT)) return;

        UniquenessComponent uniqueness = player.getData(ModAttachments.UNIQUENESS_COMPONENT);
        String sefirot = SefirotData.get(player.server).getClaimedSefirot(player.getUUID());
        boolean hasUniqueness = uniqueness.hasUniqueness() && !uniqueness.getUniquenessPathway().isEmpty();
        boolean hasSefirot = sefirot != null && !sefirot.isEmpty();
        if (!hasUniqueness && !hasSefirot) return;

        CompoundTag pending = new CompoundTag();
        if (hasUniqueness) {
            pending.putString("uniqueness", uniqueness.getUniquenessPathway());
            pending.putInt("kills", uniqueness.getKillCount());
        }
        if (hasSefirot) {
            pending.putString("sefirot", sefirot);
            // Lock it straight away, so the pathway check can't take it while the player is dead
            player.getPersistentData().putString(LOCKED_SEFIROT, sefirot);
        }
        pending.putLong("time", player.level().getGameTime());
        player.getPersistentData().put(PENDING, pending);
    }

    /** Carry the snapshot and the lock over to the respawned player. */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        CompoundTag oldData = event.getOriginal().getPersistentData();
        CompoundTag newData = event.getEntity().getPersistentData();
        if (oldData.contains(PENDING)) newData.put(PENDING, oldData.getCompound(PENDING).copy());
        if (oldData.contains(LOCKED_SEFIROT)) newData.putString(LOCKED_SEFIROT, oldData.getString(LOCKED_SEFIROT));
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) return;
        CompoundTag data = player.getPersistentData();

        if (data.contains(PENDING)) {
            CompoundTag pending = data.getCompound(PENDING);
            // Wait a couple of ticks, so LOTMCraft's own death clean-up has already run
            if (player.level().getGameTime() - pending.getLong("time") < 2) return;
            data.remove(PENDING);
            restore(player, pending);
            return;
        }

        // A locked Sefirot the player gave up or swapped for another stops being locked
        if (data.contains(LOCKED_SEFIROT) && player.tickCount % 20 == 0) {
            String claimed = SefirotData.get(player.server).getClaimedSefirot(player.getUUID());
            if (!data.getString(LOCKED_SEFIROT).equals(claimed)) data.remove(LOCKED_SEFIROT);
        }
    }

    private static void restore(ServerPlayer player, CompoundTag pending) {
        if (pending.contains("uniqueness")) {
            String pathway = pending.getString("uniqueness");
            UniquenessComponent uniqueness = player.getData(ModAttachments.UNIQUENESS_COMPONENT);
            uniqueness.setHasUniqueness(true);
            uniqueness.setUniquenessPathway(pathway);
            uniqueness.setKillCount(pending.getInt("kills"));
            BeyonderData.playerMap.setUniqueness(player, pathway);
            PacketHandler.syncUniquenessToPlayer(player);
        }
        if (pending.contains("sefirot")) {
            String sefirot = pending.getString("sefirot");
            SefirotData sefirotData = SefirotData.get(player.server);
            String claimed = sefirotData.getClaimedSefirot(player.getUUID());
            if (claimed == null || claimed.isEmpty()) {
                if (!sefirotData.claimSefirot(player.getUUID(), sefirot)) {
                    // Someone else took it in the meantime; it can't be given back
                    player.getPersistentData().remove(LOCKED_SEFIROT);
                    return;
                }
            }
            BeyonderData.playerMap.setSefirot(player.getUUID(), sefirot);
            player.getPersistentData().putString(LOCKED_SEFIROT, sefirot);
        }
    }
}
