package com.green.lotmcraftfixes.passives;

import com.green.lotmcraftfixes.LotmcraftFixes;
import com.green.lotmcraftfixes.settings.FixSettings;
import com.mojang.serialization.Codec;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.events.BeyonderDataTickHandler;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Lets a player switch individual passive abilities off and on again.
 *
 * Every LOTMCraft passive goes through PassiveAbility.shouldApplyTo before it ticks or reacts
 * to events, so PassiveDisableMixin makes that return false for passives on the player's
 * disabled list. The list is saved on the player, kept through death, and synced to their client
 * so the Introspect screen can mark disabled passives.
 */
public final class DisabledPassives {
    private DisabledPassives() {}

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, LotmcraftFixes.MODID);

    public static final Supplier<AttachmentType<List<String>>> DISABLED = ATTACHMENTS.register("disabled_passives",
            () -> AttachmentType.<List<String>>builder(() -> List.of())
                    .serialize(Codec.STRING.listOf())
                    .copyOnDeath()
                    .build());

    /** Passives that can never be switched off: drawbacks, and ones whose effects would get stuck if switched off. */
    public static final Set<String> UNTOGGLEABLE = Set.of(
            "solar_sensitivity_ability",
            "whispers_ability",
            "passive_calamity_attraction_ability",
            "knowledge_pursuit_ability",
            "eyes_of_mystery_prying_ability",
            "pure_idealism_ability",
            "last_chance_emperor_ability");

    public static boolean canToggle(String id) {
        return !UNTOGGLEABLE.contains(id);
    }

    private static final int RESET = -1;

    /** Disabled passive ids of the local player: what the server last sent, plus clicks it has not answered yet. Client side only. */
    private static volatile Set<String> clientDisabled = Set.of();
    private static Set<String> serverDisabled = Set.of();
    private static final Map<Integer, TogglePayload> PENDING = new LinkedHashMap<>();
    private static int lastClick;

    /** While true on this thread, disabled passives still count as applying (used to list them in the UI). */
    private static final ThreadLocal<Boolean> BYPASS = ThreadLocal.withInitial(() -> false);

    public static void init(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        modBus.addListener(DisabledPassives::registerPayloads);
        NeoForge.EVENT_BUS.addListener(DisabledPassives::onLogin);
        NeoForge.EVENT_BUS.addListener(DisabledPassives::onRespawn);
        NeoForge.EVENT_BUS.addListener(DisabledPassives::onChangeDimension);
    }

    // ---------------------------------------------------------------- queries

    public static boolean isBypassing() {
        return BYPASS.get();
    }

    /** Runs the action with disabled passives still counted as applying. */
    public static <T> T withBypass(Supplier<T> action) {
        boolean old = BYPASS.get();
        BYPASS.set(true);
        try {
            return action.get();
        } finally {
            BYPASS.set(old);
        }
    }

    /** Is the "Passive switching" world setting on? When it's off, every passive works and none can be switched off. */
    public static boolean switchingEnabled() {
        return FixSettings.isOn(FixSettings.PASSIVE_SWITCHING);
    }

    public static boolean isDisabled(LivingEntity entity, String id) {
        if (!canToggle(id)) return false;
        if (!(entity instanceof Player player)) return false;
        if (!switchingEnabled()) return false;
        if (player.level().isClientSide) {
            return isLocalPlayer(player) && clientDisabled.contains(id);
        }
        return player.getData(DISABLED).contains(id);
    }

    /** For the Introspect screen: is this passive disabled for the local player? */
    public static boolean isDisabledOnClient(String id) {
        return canToggle(id) && FixSettings.isOnClient(FixSettings.PASSIVE_SWITCHING) && clientDisabled.contains(id);
    }

    /**
     * The "Passive switching" world setting changed. Players keep their choices, but while it's off
     * every passive they switched off works again, so let those passives set themselves up (or clean up).
     */
    public static void onSwitchingChanged(MinecraftServer server, boolean nowOn) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            BeyonderDataTickHandler.invalidateCache(player);
            for (String id : player.getData(DISABLED)) {
                if (!canToggle(id)) continue;
                for (PassiveAbility ability : owned(player, id)) {
                    if (nowOn) switchedOff(player, ability); else ability.onPassiveAbilityGained(player, player.serverLevel());
                }
            }
        }
    }

    /** The client received new world settings: the local player's passive caches may be out of date. */
    public static void onClientSettingsChanged(Player player) {
        if (player != null) BeyonderDataTickHandler.invalidateCache(player);
    }

    private static boolean isLocalPlayer(Player player) {
        // Avoid loading client classes on a dedicated server: only reached when level is client side
        return ClientSide.isLocalPlayer(player);
    }

    // ---------------------------------------------------------------- toggling (server)

    /** Every registered passive with this id that the player has. LOTMCraft registers a few ids twice. */
    private static List<PassiveAbility> owned(ServerPlayer player, String id) {
        List<PassiveAbility> found = new ArrayList<>();
        for (PassiveAbility ability : PassiveAbilityHandler.passiveAbilities) {
            if (!ability.getId().equals(id)) continue;
            ability.invalidateCache(player);
            if (withBypass(() -> ability.shouldApplyTo(player))) found.add(ability);
        }
        return found;
    }

    /** Switches a passive off or on. Asking for the state it is already in does nothing. */
    public static void setDisabled(ServerPlayer player, String id, boolean disable) {
        PassiveAbility ability = PassiveAbilityHandler.getById(id);
        if (ability == null) return;
        if (!switchingEnabled()) {
            player.displayClientMessage(Component.translatable("passive.lotmcraft_fixes.switching_off").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (!canToggle(id)) {
            player.displayClientMessage(Component.translatable("passive.lotmcraft_fixes.cannot_disable",
                    ability.getName().copy().withStyle(ChatFormatting.WHITE)).withStyle(ChatFormatting.GRAY), true);
            return;
        }

        Set<String> disabled = new HashSet<>(player.getData(DISABLED));
        if (disabled.contains(id) == disable) return;
        List<PassiveAbility> owned = owned(player, id);
        // Only passives the player actually has can be switched off
        if (disable && owned.isEmpty()) return;
        if (disable) disabled.add(id); else disabled.remove(id);
        player.setData(DISABLED, List.copyOf(disabled));

        // Make LOTMCraft re-check which passives apply, then let this one clean up (or set itself up again)
        BeyonderDataTickHandler.invalidateCache(player);
        for (PassiveAbility passive : owned) {
            if (disable) switchedOff(player, passive); else passive.onPassiveAbilityGained(player, player.serverLevel());
        }

        player.displayClientMessage(Component.translatable(
                disable ? "passive.lotmcraft_fixes.disabled" : "passive.lotmcraft_fixes.enabled",
                ability.getName().copy().withStyle(ChatFormatting.WHITE))
                .withStyle(disable ? ChatFormatting.RED : ChatFormatting.GREEN), true);
    }

    private static void switchedOff(ServerPlayer player, PassiveAbility passive) {
        passive.onPassiveAbilityRemoved(player, player.serverLevel());
        PassiveLeftovers.clear(player, passive);
    }

    /** ack: the last click this answers, 0 for none, or RESET when the client should forget its pending clicks. */
    private static void sync(ServerPlayer player, int ack) {
        PacketDistributor.sendToPlayer(player, new SyncPayload(new ArrayList<>(player.getData(DISABLED)), ack));
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) sync(sp, RESET);
    }

    private static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) sync(sp, 0);
    }

    private static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) sync(sp, 0);
    }

    // ---------------------------------------------------------------- network

    public record TogglePayload(String id, boolean disable, int click) implements CustomPacketPayload {
        public static final Type<TogglePayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(LotmcraftFixes.MODID, "toggle_passive"));
        public static final StreamCodec<ByteBuf, TogglePayload> CODEC =
                StreamCodec.composite(ByteBufCodecs.STRING_UTF8, TogglePayload::id, ByteBufCodecs.BOOL, TogglePayload::disable,
                        ByteBufCodecs.VAR_INT, TogglePayload::click, TogglePayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SyncPayload(List<String> ids, int ack) implements CustomPacketPayload {
        public static final Type<SyncPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(LotmcraftFixes.MODID, "sync_disabled_passives"));
        public static final StreamCodec<ByteBuf, SyncPayload> CODEC =
                StreamCodec.composite(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), SyncPayload::ids,
                        ByteBufCodecs.VAR_INT, SyncPayload::ack, SyncPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("2");
        registrar.playToServer(TogglePayload.TYPE, TogglePayload.CODEC, DisabledPassives::handleToggle);
        registrar.playToClient(SyncPayload.TYPE, SyncPayload.CODEC, DisabledPassives::handleSync);
    }

    private static void handleToggle(TogglePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer sp)) return;
            setDisabled(sp, payload.id(), payload.disable());
            sync(sp, payload.click()); // also when refused, so the client's icon goes back
        });
    }

    private static void handleSync(SyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            serverDisabled = Set.copyOf(payload.ids());
            if (payload.ack() == RESET) PENDING.clear();
            else PENDING.keySet().removeIf(click -> click <= payload.ack());
            updateClient(context.player());
        });
    }

    private static void updateClient(Player player) {
        Set<String> now = new HashSet<>(serverDisabled);
        for (TogglePayload click : PENDING.values()) {
            if (click.disable()) now.add(click.id()); else now.remove(click.id());
        }
        if (now.equals(clientDisabled)) return;
        clientDisabled = Set.copyOf(now);
        // Client-side copies of the passive caches may hold the old answer
        if (player != null) BeyonderDataTickHandler.invalidateCache(player);
    }

    /** Switches a passive off or on: shown at once, then confirmed or undone by the server. Client side. */
    public static void requestToggle(Player player, String id) {
        TogglePayload click = new TogglePayload(id, !clientDisabled.contains(id), ++lastClick);
        PENDING.put(click.click(), click);
        updateClient(player);
        PacketDistributor.sendToServer(click);
    }

    /** Keeps client-only class references out of the common code path. */
    private static final class ClientSide {
        static boolean isLocalPlayer(Player player) {
            return net.minecraft.client.Minecraft.getInstance().player == player;
        }
    }
}
