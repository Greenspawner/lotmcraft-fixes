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
import java.util.List;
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

    /** Disabled passive ids of the local player, as last sent by the server. Client side only. */
    private static volatile Set<String> clientDisabled = Set.of();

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
                PassiveAbility ability = PassiveAbilityHandler.getById(id);
                if (ability == null || !canToggle(id)) continue;
                ability.invalidateCache(player);
                if (!withBypass(() -> ability.shouldApplyTo(player))) continue;
                if (nowOn) {
                    ability.onPassiveAbilityRemoved(player, player.serverLevel());
                } else {
                    ability.onPassiveAbilityGained(player, player.serverLevel());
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

    public static void toggle(ServerPlayer player, String id) {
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
        boolean nowDisabled;
        if (disabled.remove(id)) {
            nowDisabled = false;
        } else {
            // Only passives the player actually has can be switched off
            boolean has = withBypass(() -> ability.shouldApplyTo(player));
            if (!has) return;
            disabled.add(id);
            nowDisabled = true;
        }
        player.setData(DISABLED, List.copyOf(disabled));

        // Let the passive clean up (or set itself up again), and make LOTMCraft re-check which passives apply
        ability.invalidateCache(player);
        BeyonderDataTickHandler.invalidateCache(player);
        if (nowDisabled) {
            ability.onPassiveAbilityRemoved(player, player.serverLevel());
        } else {
            ability.onPassiveAbilityGained(player, player.serverLevel());
        }

        player.displayClientMessage(Component.translatable(
                nowDisabled ? "passive.lotmcraft_fixes.disabled" : "passive.lotmcraft_fixes.enabled",
                ability.getName().copy().withStyle(ChatFormatting.WHITE))
                .withStyle(nowDisabled ? ChatFormatting.RED : ChatFormatting.GREEN), true);
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SyncPayload(new ArrayList<>(player.getData(DISABLED))));
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) sync(sp);
    }

    private static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) sync(sp);
    }

    private static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) sync(sp);
    }

    // ---------------------------------------------------------------- network

    public record TogglePayload(String id) implements CustomPacketPayload {
        public static final Type<TogglePayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(LotmcraftFixes.MODID, "toggle_passive"));
        public static final StreamCodec<ByteBuf, TogglePayload> CODEC =
                ByteBufCodecs.STRING_UTF8.map(TogglePayload::new, TogglePayload::id);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SyncPayload(List<String> ids) implements CustomPacketPayload {
        public static final Type<SyncPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(LotmcraftFixes.MODID, "sync_disabled_passives"));
        public static final StreamCodec<ByteBuf, SyncPayload> CODEC =
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).map(SyncPayload::new, SyncPayload::ids);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(TogglePayload.TYPE, TogglePayload.CODEC, DisabledPassives::handleToggle);
        registrar.playToClient(SyncPayload.TYPE, SyncPayload.CODEC, DisabledPassives::handleSync);
    }

    private static void handleToggle(TogglePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer sp) toggle(sp, payload.id());
        });
    }

    private static void handleSync(SyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            clientDisabled = Set.copyOf(payload.ids());
            // Client-side copies of the passive caches may hold the old answer
            Player player = context.player();
            BeyonderDataTickHandler.invalidateCache(player);
        });
    }

    /** Asks the server to switch a passive off or on. Client side. */
    public static void requestToggle(String id) {
        PacketDistributor.sendToServer(new TogglePayload(id));
    }

    /** Keeps client-only class references out of the common code path. */
    private static final class ClientSide {
        static boolean isLocalPlayer(Player player) {
            return net.minecraft.client.Minecraft.getInstance().player == player;
        }
    }
}
