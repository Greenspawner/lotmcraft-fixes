package com.green.lotmcraftfixes.firearmor;

import com.green.lotmcraftfixes.LotmcraftFixes;
import com.green.lotmcraftfixes.settings.FixSettings;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.red_priest_pathway.FirePlateEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PriestFlameVariants;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fire Armor with its state kept per player. LOTMCraft keeps the wearer, the plates, the shard count and the
 * hit cooldown in single static fields, so a second Red Priest putting it on takes over (or cancels) the first
 * one's armor. This is the same behaviour, kept separately for each wearer (FireArmorPerPlayerMixin routes to it).
 *
 * The switch is read when the armor is put on: armor started while it was off keeps running on LOTMCraft's
 * own code until it ends.
 */
@EventBusSubscriber(modid = LotmcraftFixes.MODID)
public final class PerPlayerFireArmor {
    private PerPlayerFireArmor() {}

    private static final ResourceLocation ARMOR_MODIFIER_ID = ResourceLocation.fromNamespaceAndPath("lotmcraft", "fire_armor");
    private static final int[] LIMITS = {3, 4, 5, 6};
    private static final int[] INTERVALS = {40, 30, 24, 20};
    private static final long HIT_COOLDOWN = 40L;

    /** Enemy sequences whose hits break every plate at once, by wearer sequence. */
    private static final Map<Integer, Set<Integer>> COSTS_ALL = Map.of(
            7, Set.of(5), 6, Set.of(), 5, Set.of(4), 4, Set.of(), 3, Set.of(2), 2, Set.of(), 1, Set.of(0), 0, Set.of());
    /** Enemy sequences whose hits break one plate, by wearer sequence. */
    private static final Map<Integer, Set<Integer>> COSTS_ONE = Map.of(
            7, Set.of(9, 8, 7, 6), 6, Set.of(9, 8, 7, 6, 5), 5, Set.of(9, 8, 7, 6, 5),
            4, Set.of(9, 8, 7, 6, 5, 4, 3), 3, Set.of(9, 8, 7, 6, 5, 4, 3),
            2, Set.of(9, 8, 7, 6, 5, 4, 3, 2, 1), 1, Set.of(9, 8, 7, 6, 5, 4, 3, 2, 1),
            0, Set.of(9, 8, 7, 6, 5, 4, 3, 2, 1, 0));

    private static final class State {
        int shards;
        long hitCooldownUntil;
        final List<FirePlateEntity> plates = new ArrayList<>();
    }

    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();

    public static boolean shouldStart() {
        return FixSettings.isOn(FixSettings.PER_PLAYER_FIRE_ARMOR);
    }

    public static boolean has(LivingEntity entity) {
        return STATES.containsKey(entity.getUUID());
    }

    /** How many plates this wearer still has, or -1 without per-player armor (for tests). */
    public static int shards(LivingEntity entity) {
        State s = STATES.get(entity.getUUID());
        return s == null ? -1 : s.shards;
    }

    public static void start(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        AttributeInstance armor = entity.getAttribute(Attributes.ARMOR);
        if (armor == null || armor.hasModifier(ARMOR_MODIFIER_ID)) return;

        int seq = BeyonderData.getSequence(entity);
        int tier = seq <= 1 ? 3 : seq <= 3 ? 2 : seq <= 5 ? 1 : 0;
        State state = new State();
        state.shards = LIMITS[tier];
        int interval = INTERVALS[tier];

        armor.addPermanentModifier(new AttributeModifier(ARMOR_MODIFIER_ID, 15.0, AttributeModifier.Operation.ADD_VALUE));
        BeyonderData.reduceSpirituality(entity, BeyonderData.getSpirituality(entity) / 10.0F);

        for (int i = 0; i < state.shards; i++) {
            FirePlateEntity plate = new FirePlateEntity(ModEntities.FIRE_PLATE.get(), level, entity.getUUID());
            plate.setPos(entity.getX() + 0.5, entity.getY(), entity.getZ());
            plate.setVariant(PriestFlameVariants.byId(seq));
            state.plates.add(plate);
            ServerScheduler.scheduleDelayed(interval, () -> {
                if (STATES.get(entity.getUUID()) == state && state.plates.contains(plate)) level.addFreshEntity(plate);
            });
        }
        STATES.put(entity.getUUID(), state);

        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0F, 0.7F);
        entity.sendSystemMessage(Component.literal("You are now shielded with fire, you are immune to the next "
                + state.shards + " attacks").withStyle(ChatFormatting.GOLD));
    }

    /** @return false when the armor is used up and the ability should be cancelled */
    public static boolean tick(LivingEntity entity) {
        State state = STATES.get(entity.getUUID());
        return state != null && state.shards > 0;
    }

    public static void stop(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        State state = STATES.remove(entity.getUUID());
        AttributeInstance armor = entity.getAttribute(Attributes.ARMOR);
        if (armor != null && armor.hasModifier(ARMOR_MODIFIER_ID)) {
            armor.removeModifier(ARMOR_MODIFIER_ID);
            entity.sendSystemMessage(Component.literal("Your armor has depleted, stay safe").withStyle(ChatFormatting.DARK_RED));
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0F, 1.2F);
        }
        if (state != null) {
            state.plates.forEach(FirePlateEntity::discard);
            state.plates.clear();
        }
    }

    /**
     * The damage check for a wearer with per-player armor.
     * @return true if the hit is blocked
     */
    public static boolean onHurt(LivingEntity entity, DamageSource source) {
        State state = STATES.get(entity.getUUID());
        if (state == null || !(source.getEntity() instanceof LivingEntity attacker)) return false;
        if (!BeyonderData.isBeyonder(attacker)) return false;

        int cost = cost(state, BeyonderData.getSequence(entity), BeyonderData.getSequence(attacker));
        if (cost == 0 || state.shards < cost) return false;
        long now = entity.level().getGameTime();
        if (now < state.hitCooldownUntil) return true;
        if (source.is(DamageTypes.PLAYER_EXPLOSION) || source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.PLAYER_ATTACK)) {
            return true;
        }

        // A blocked Beyonder attack breaks plates
        state.shards -= cost;
        state.hitCooldownUntil = now + HIT_COOLDOWN;
        entity.playSound(SoundEvents.BELL_RESONATE, 1.0F, 1.0F);
        if (state.shards > 0) {
            entity.sendSystemMessage(Component.literal("Your fire armor protected you.").withStyle(ChatFormatting.RED));
        }
        if (!state.plates.isEmpty()) {
            state.plates.removeLast().discard();
            float divisor = FixSettings.isOn(FixSettings.FIRE_ARMOR_COST) ? 50.0F : 2.0F;
            BeyonderData.reduceSpirituality(entity, BeyonderData.getSpirituality(entity) / divisor);
        }
        return true;
    }

    private static int cost(State state, int wearerSeq, int enemySeq) {
        if (wearerSeq <= enemySeq) return 1;
        if (COSTS_ALL.getOrDefault(wearerSeq, Set.of()).contains(enemySeq)) return state.shards;
        return COSTS_ONE.getOrDefault(wearerSeq, Set.of()).contains(enemySeq) ? 1 : 0;
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide && has(entity) && onHurt(entity, event.getSource())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (player.level() instanceof ServerLevel level && has(player)) stop(level, player);
    }
}
