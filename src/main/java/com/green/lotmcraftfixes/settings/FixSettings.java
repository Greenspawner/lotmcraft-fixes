package com.green.lotmcraftfixes.settings;

import com.green.lotmcraftfixes.LotmcraftFixes;
import com.green.lotmcraftfixes.passives.DisabledPassives;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.util.thread.EffectiveSide;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * World-wide on/off switches for the changes LOTMCraft Fixes makes. Switches start on, except those in OFF_BY_DEFAULT.
 *
 * The values are saved with the world, sent to every player so client-side parts follow them too,
 * and can only be changed by the singleplayer host or an operator (permission level 2).
 */
public final class FixSettings {
    private FixSettings() {}

    public static final String SPEAR_DISMOUNT = "spear_dismount";
    public static final String PLANT_NURTURING = "plant_nurturing";
    public static final String PERMANENT_SEALS = "permanent_seals";
    public static final String FIRE_RAVENS = "fire_ravens";
    public static final String ARTIFACT_SHATTERING = "artifact_shattering";
    public static final String CHARACTERISTIC_DESPAWN = "characteristic_despawn";
    public static final String SPIRIT_VISION_NAMES = "spirit_vision_names";
    public static final String FOOL_CARD_DROPS = "fool_card_drops";
    public static final String PASSIVE_SWITCHING = "passive_switching";
    public static final String ACTING_PARAGON = "acting_paragon";
    public static final String ACTING_HANGED_MAN = "acting_hanged_man";
    public static final String LOCK_UNIQUENESS_SEFIROT = "lock_uniqueness_sefirot";
    public static final String FIRE_ARMOR_COST = "fire_armor_cost";
    public static final String LAST_CHANCE_THRESHOLDS = "last_chance_thresholds";
    public static final String PER_PLAYER_FIRE_ARMOR = "per_player_fire_armor";
    public static final String SOLAR_AURA_REGEN = "solar_aura_regen";
    public static final String SOLAR_AURA_ALLIES = "solar_aura_allies";
    public static final String CONVERGENCE_TIMER = "convergence_timer";
    public static final String LOST_CONTROL_REGRESSION = "lost_control_regression";
    public static final String STACK_PROMPT = "stack_prompt";

    public static final List<String> IDS = List.of(SPEAR_DISMOUNT, PLANT_NURTURING, PERMANENT_SEALS, FIRE_RAVENS,
            ARTIFACT_SHATTERING, CHARACTERISTIC_DESPAWN, SPIRIT_VISION_NAMES, FOOL_CARD_DROPS, PASSIVE_SWITCHING,
            ACTING_PARAGON, ACTING_HANGED_MAN, LOCK_UNIQUENESS_SEFIROT, FIRE_ARMOR_COST,
            LAST_CHANCE_THRESHOLDS, PER_PLAYER_FIRE_ARMOR, SOLAR_AURA_REGEN,
            SOLAR_AURA_ALLIES, CONVERGENCE_TIMER, LOST_CONTROL_REGRESSION, STACK_PROMPT);

    /** Switches that start off in a world until someone turns them on; all others start on. */
    public static final Set<String> OFF_BY_DEFAULT = Set.of(LOCK_UNIQUENESS_SEFIROT, LOST_CONTROL_REGRESSION);

    public static boolean defaultValue(String id) {
        return !OFF_BY_DEFAULT.contains(id);
    }

    private static final Map<String, Boolean> SERVER_VALUES = new ConcurrentHashMap<>();
    private static volatile Map<String, Boolean> clientValues = Map.of();

    // ---------------------------------------------------------------- reading

    /** Is this change switched on? Uses the server's values on the server thread, the synced copy on the client. */
    public static boolean isOn(String id) {
        boolean server = FMLEnvironment.dist.isDedicatedServer() || EffectiveSide.get().isServer();
        return (server ? SERVER_VALUES : clientValues).getOrDefault(id, defaultValue(id));
    }

    /** The synced copy, for the settings panel. */
    public static boolean isOnClient(String id) {
        return clientValues.getOrDefault(id, defaultValue(id));
    }

    // ---------------------------------------------------------------- changing (server)

    public static boolean canChange(ServerPlayer player) {
        return player.server.isSingleplayerOwner(player.getGameProfile()) || player.hasPermissions(2);
    }

    /** Sets a switch, saves it with the world and tells every player. */
    public static void set(MinecraftServer server, String id, boolean on) {
        if (!IDS.contains(id)) return;
        boolean old = SERVER_VALUES.getOrDefault(id, defaultValue(id));
        SERVER_VALUES.put(id, on);
        Data data = data(server);
        data.values.put(id, on);
        data.setDirty();
        if (old != on && PASSIVE_SWITCHING.equals(id)) {
            DisabledPassives.onSwitchingChanged(server, on);
        }
        PacketDistributor.sendToAllPlayers(new SyncPayload(new HashMap<>(SERVER_VALUES)));
    }

    // ---------------------------------------------------------------- saving

    private static final String DATA_NAME = "lotmcraft_fixes_settings";

    private static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), DATA_NAME);
    }

    public static final class Data extends SavedData {
        final Map<String, Boolean> values = new HashMap<>();

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            for (String key : tag.getAllKeys()) d.values.put(key, tag.getBoolean(key));
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            values.forEach(tag::putBoolean);
            return tag;
        }
    }

    // ---------------------------------------------------------------- lifecycle

    public static void init(IEventBus modBus) {
        modBus.addListener(FixSettings::registerPayloads);
        NeoForge.EVENT_BUS.addListener(FixSettings::onServerStarted);
        NeoForge.EVENT_BUS.addListener(FixSettings::onServerStopped);
        NeoForge.EVENT_BUS.addListener(FixSettings::onLogin);
    }

    private static void onServerStarted(ServerStartedEvent event) {
        SERVER_VALUES.clear();
        SERVER_VALUES.putAll(data(event.getServer()).values);
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        SERVER_VALUES.clear();
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            PacketDistributor.sendToPlayer(sp, new SyncPayload(new HashMap<>(SERVER_VALUES)));
        }
    }

    // ---------------------------------------------------------------- network

    public record SyncPayload(Map<String, Boolean> values) implements CustomPacketPayload {
        public static final Type<SyncPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(LotmcraftFixes.MODID, "sync_fix_settings"));
        public static final StreamCodec<ByteBuf, SyncPayload> CODEC =
                ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.BOOL)
                        .map(m -> new SyncPayload(m), p -> new HashMap<>(p.values()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SetPayload(String id, boolean on) implements CustomPacketPayload {
        public static final Type<SetPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(LotmcraftFixes.MODID, "set_fix_setting"));
        public static final StreamCodec<ByteBuf, SetPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, SetPayload::id, ByteBufCodecs.BOOL, SetPayload::on, SetPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToClient(SyncPayload.TYPE, SyncPayload.CODEC, FixSettings::handleSync);
        registrar.playToServer(SetPayload.TYPE, SetPayload.CODEC, FixSettings::handleSet);
    }

    private static void handleSync(SyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            clientValues = Map.copyOf(payload.values());
            DisabledPassives.onClientSettingsChanged(context.player());
        });
    }

    private static void handleSet(SetPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            handleSetRequest(player, payload.id(), payload.on());
        });
    }

    /** A player asked to change a switch. Only the singleplayer host or an operator may. */
    public static boolean handleSetRequest(ServerPlayer player, String id, boolean on) {
        if (!canChange(player)) {
            player.displayClientMessage(Component.translatable("fixes.lotmcraft_fixes.no_permission").withStyle(ChatFormatting.RED), true);
            return false;
        }
        set(player.server, id, on);
        return true;
    }

    /** Asks the server to change a switch. Client side. */
    public static void requestSet(String id, boolean on) {
        PacketDistributor.sendToServer(new SetPayload(id, on));
    }
}
