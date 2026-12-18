package com.green.lotmcraftfixes.acting;

import com.green.lotmcraftfixes.LotmcraftFixes;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.acting.ActingHandler;
import de.jakob.lotm.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.RandomizableContainer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.entity.player.AnvilRepairEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fires the acting events used by the Paragon and Hanged Man acting methods (FixesActingTasks) that
 * LOTMCraft doesn't fire itself. LOTMCraft decides whether an event counts: only a task registered for
 * the player's current pathway and sequence, and not on cooldown, digests anything.
 */
@EventBusSubscriber(modid = LotmcraftFixes.MODID)
public final class FixesActingEvents {
    private FixesActingEvents() {}

    private static final Set<Item> MECHANISMS = Set.of(Items.PISTON, Items.STICKY_PISTON, Items.OBSERVER,
            Items.COMPARATOR, Items.REPEATER, Items.DISPENSER, Items.DROPPER);
    private static final Set<Item> RAW_MEAT = Set.of(Items.BEEF, Items.PORKCHOP, Items.MUTTON, Items.CHICKEN,
            Items.RABBIT, Items.ROTTEN_FLESH);

    private record Death(Level level, BlockPos pos, long time) {}

    /** Recent deaths, for reading a battle site; kept for 5 minutes. */
    private static final List<Death> RECENT_DEATHS = new ArrayList<>();
    private static final long BATTLE_SITE_TICKS = 6000L;
    private static final double BATTLE_SITE_RANGE = 32.0;

    /** Players who have dropped below a quarter of their health and not yet healed back to full. */
    private static final Set<UUID> WOUNDED = ConcurrentHashMap.newKeySet();

    private static void act(ServerPlayer player, String id) {
        ActingHandler.onActingEvent(player, id);
    }

    @SubscribeEvent
    public static void onCraft(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && MECHANISMS.contains(event.getCrafting().getItem())) {
            act(player, "craft_mechanism");
        }
    }

    /** The first opening of a structure's loot chest (the loot table is still set until it's opened). */
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        BlockEntity be = event.getLevel().getBlockEntity(event.getPos());
        if (be instanceof RandomizableContainer container && container.getLootTable() != null) {
            act(player, "open_structure_chest");
        }
    }

    @SubscribeEvent
    public static void onAnvilTake(AnvilRepairEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack out = event.getOutput();
        if (out.is(ModItems.SEALED_ARTIFACT_GEM.get()) || out.is(ModItems.SEALED_ARTIFACT_STAR.get())
                || out.is(ModItems.SEALED_ARTIFACT_BELL.get()) || out.is(ModItems.SEALED_ARTIFACT_CHAIN.get())) {
            act(player, "craft_sealed_artifact");
        }
    }

    /** Looking up at the night sky through a spyglass. */
    @SubscribeEvent
    public static void onUseTick(LivingEntityUseItemEvent.Tick event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !event.getItem().is(Items.SPYGLASS)) return;
        Level level = player.level();
        if (level.isNight() && player.getXRot() < -30.0F && level.canSeeSky(player.blockPosition().above())) {
            act(player, "observe_night_sky");
        }
    }

    @SubscribeEvent
    public static void onFinishEating(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer player && RAW_MEAT.contains(event.getItem().getItem())) {
            act(player, "eat_raw_meat");
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        // Health is watched every tick so a quick heal isn't missed
        float hp = player.getHealth() / player.getMaxHealth();
        if (hp < 0.25F && player.isAlive()) {
            WOUNDED.add(player.getUUID());
        } else if (hp >= 1.0F && WOUNDED.remove(player.getUUID())) {
            act(player, "regenerate_from_low_health");
        }

        if (player.tickCount % 40 != 0) return;
        Level level = player.level();
        BlockPos pos = player.blockPosition();
        if (level.isNight() && level.getMoonPhase() == 0 && level.canSeeSky(pos.above())) {
            act(player, "witness_full_moon");
        }
        if (level.getBiome(pos).is(Biomes.DEEP_DARK)) {
            act(player, "listen_in_deep_dark");
        }
        SanityComponent sanity = player.getData(ModAttachments.SANITY_COMPONENT);
        if (sanity.getSanity() < 0.5F) {
            act(player, "endure_low_sanity");
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        WOUNDED.remove(event.getEntity().getUUID());
    }

    /** A golem built from iron blocks and a pumpkin, credited to the nearest player. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel level)) return;
        if (event.getEntity() instanceof IronGolem golem && golem.isPlayerCreated()
                && level.getNearestPlayer(golem, 8.0) instanceof ServerPlayer player) {
            act(player, "build_iron_golem");
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        long now = victim.level().getGameTime();
        synchronized (RECENT_DEATHS) {
            RECENT_DEATHS.removeIf(d -> now - d.time() > BATTLE_SITE_TICKS || d.time() > now);
            RECENT_DEATHS.add(new Death(victim.level(), victim.blockPosition(), now));
        }
        Entity killer = event.getSource().getEntity();
        if (killer instanceof ServerPlayer player && victim instanceof AbstractIllager) {
            act(player, "kill_illager");
        }
    }

    /** Using Environment Controller near where something died in the last few minutes. */
    @SubscribeEvent
    public static void onAbilityUsed(AbilityUsedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getAbility() == null) return;
        if (!"environment_controller_ability".equals(event.getAbility().getId())) return;
        long now = player.level().getGameTime();
        boolean nearDeath;
        synchronized (RECENT_DEATHS) {
            nearDeath = RECENT_DEATHS.stream().anyMatch(d -> d.level() == player.level() && now - d.time() <= BATTLE_SITE_TICKS
                    && d.pos().closerToCenterThan(player.position(), BATTLE_SITE_RANGE));
        }
        if (nearDeath) act(player, "read_battle_site");
    }

    /** Another player opening a book this player wrote. */
    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer reader)) return;
        WrittenBookContent book = event.getItemStack().get(DataComponents.WRITTEN_BOOK_CONTENT);
        if (book == null || book.author().equals(reader.getGameProfile().getName())) return;
        ServerPlayer author = reader.server.getPlayerList().getPlayerByName(book.author());
        if (author != null) act(author, "book_read_by_other");
    }

    /** A player earning an advancement counts as being taught by every player near them. */
    @SubscribeEvent
    public static void onAdvancement(AdvancementEvent.AdvancementEarnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer student)) return;
        if (event.getAdvancement().value().display().isEmpty()) return; // recipes and other hidden ones
        for (ServerPlayer teacher : student.serverLevel().players()) {
            if (teacher != student && teacher.distanceToSqr(student) <= 16.0 * 16.0) {
                act(teacher, "student_earns_advancement");
            }
        }
    }

    /** Hero of the Village is given to the players who won a raid. */
    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getEffectInstance().is(MobEffects.HERO_OF_THE_VILLAGE)) {
            act(player, "win_raid");
        }
    }

    /** A zombie villager cured back into a villager, credited to the nearest player. */
    @SubscribeEvent
    public static void onConversion(LivingConversionEvent.Post event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) return;
        if (event.getEntity() instanceof ZombieVillager && event.getOutcome() instanceof Villager villager
                && level.getNearestPlayer(villager, 16.0) instanceof ServerPlayer player) {
            act(player, "cure_zombie_villager");
        }
    }

    /** A candle placed where there is no light. */
    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getPlacedBlock().is(BlockTags.CANDLES)
                && player.level().getMaxLocalRawBrightness(event.getPos()) <= 4) {
            act(player, "place_candle_in_darkness");
        }
    }
}
