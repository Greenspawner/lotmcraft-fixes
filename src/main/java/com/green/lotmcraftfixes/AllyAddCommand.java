package com.green.lotmcraftfixes;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import de.jakob.lotm.attachments.AllyComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

@EventBusSubscriber(modid = LotmcraftFixes.MODID)
public class AllyAddCommand {

    private static final long EXPIRY_MS = 24L * 60L * 60L * 1000L;

    // ---------- Saved storage for requests sent to offline players ----------

    public static class PendingRequests extends SavedData {
        // target uuid -> (requester uuid -> requester name)
        private final Map<UUID, Map<UUID, String>> pending = new HashMap<>();

        public static PendingRequests get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(PendingRequests::new, PendingRequests::load, null),
                "lotmcraft_fixes_pending_ally_requests");
        }

        public static PendingRequests load(CompoundTag tag, HolderLookup.Provider provider) {
            PendingRequests data = new PendingRequests();
            ListTag list = tag.getList("entries", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag e = list.getCompound(i);
                data.pending
                    .computeIfAbsent(e.getUUID("target"), k -> new HashMap<>())
                    .put(e.getUUID("requester"), e.getString("name"));
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            ListTag list = new ListTag();
            pending.forEach((target, map) -> map.forEach((requester, name) -> {
                CompoundTag e = new CompoundTag();
                e.putUUID("target", target);
                e.putUUID("requester", requester);
                e.putString("name", name);
                list.add(e);
            }));
            tag.put("entries", list);
            return tag;
        }

        public boolean has(UUID target, UUID requester) {
            Map<UUID, String> m = pending.get(target);
            return m != null && m.containsKey(requester);
        }

        public void add(UUID target, UUID requester, String name) {
            pending.computeIfAbsent(target, k -> new HashMap<>()).put(requester, name);
            setDirty();
        }

        public Map<UUID, String> take(UUID target) {
            Map<UUID, String> m = pending.remove(target);
            if (m != null) setDirty();
            return m;
        }

        public Map<UUID, Map<UUID, String>> all() {
            return pending;
        }

        public void remove(UUID target, UUID requester) {
            Map<UUID, String> m = pending.get(target);
            if (m != null && m.remove(requester) != null) {
                if (m.isEmpty()) pending.remove(target);
                setDirty();
            }
        }
    }

    // ---------- Saved storage for request timestamps (for expiry) ----------

    public static class RequestTimes extends SavedData {
        // target uuid -> (requester uuid -> time created, epoch millis)
        private final Map<UUID, Map<UUID, Long>> times = new HashMap<>();

        public static RequestTimes get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(RequestTimes::new, RequestTimes::load, null),
                "lotmcraft_fixes_ally_request_times");
        }

        public static RequestTimes load(CompoundTag tag, HolderLookup.Provider provider) {
            RequestTimes data = new RequestTimes();
            ListTag list = tag.getList("entries", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag e = list.getCompound(i);
                data.times
                    .computeIfAbsent(e.getUUID("target"), k -> new HashMap<>())
                    .put(e.getUUID("requester"), e.getLong("time"));
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            ListTag list = new ListTag();
            times.forEach((target, map) -> map.forEach((requester, time) -> {
                CompoundTag e = new CompoundTag();
                e.putUUID("target", target);
                e.putUUID("requester", requester);
                e.putLong("time", time);
                list.add(e);
            }));
            tag.put("entries", list);
            return tag;
        }

        public void touch(UUID target, UUID requester) {
            times.computeIfAbsent(target, k -> new HashMap<>()).put(requester, System.currentTimeMillis());
            setDirty();
        }

        public void stampIfMissing(UUID target, UUID requester) {
            Map<UUID, Long> m = times.computeIfAbsent(target, k -> new HashMap<>());
            if (!m.containsKey(requester)) {
                m.put(requester, System.currentTimeMillis());
                setDirty();
            }
        }

        public boolean isExpired(UUID target, UUID requester) {
            Map<UUID, Long> m = times.get(target);
            Long t = m == null ? null : m.get(requester);
            return t != null && System.currentTimeMillis() - t > EXPIRY_MS;
        }

        public void remove(UUID target, UUID requester) {
            Map<UUID, Long> m = times.get(target);
            if (m != null && m.remove(requester) != null) {
                if (m.isEmpty()) times.remove(target);
                setDirty();
            }
        }

        // Drop timestamps for requests that no longer exist (accepted or declined elsewhere)
        public void retainOnly(UUID target, Set<UUID> validRequesters) {
            Map<UUID, Long> m = times.get(target);
            if (m != null && m.keySet().retainAll(validRequesters)) {
                if (m.isEmpty()) times.remove(target);
                setDirty();
            }
        }
    }

    // ---------- Known players (everyone who ever joined) ----------

    private static Map<String, UUID> knownPlayers(MinecraftServer server) {
        Map<String, UUID> result = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        File dir = server.getWorldPath(LevelResource.PLAYER_DATA_DIR).toFile();
        File[] files = dir.listFiles((d, name) -> name.endsWith(".dat"));
        if (files != null && server.getProfileCache() != null) {
            for (File f : files) {
                try {
                    String base = f.getName().substring(0, f.getName().length() - 4);
                    UUID uuid = UUID.fromString(base);
                    server.getProfileCache().get(uuid).ifPresent(p -> result.put(p.getName(), uuid));
                } catch (IllegalArgumentException ignored) {
                    // not a UUID-named file
                }
            }
        }

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            result.put(p.getName().getString(), p.getUUID());
        }
        return result;
    }

    private static final SuggestionProvider<CommandSourceStack> KNOWN_PLAYERS = (ctx, builder) -> {
        ServerPlayer self = ctx.getSource().getPlayer();
        Map<String, UUID> known = knownPlayers(ctx.getSource().getServer());
        List<String> names = known.entrySet().stream()
            .filter(e -> self == null || !e.getValue().equals(self.getUUID()))
            .map(Map.Entry::getKey)
            .toList();
        return SharedSuggestionProvider.suggest(names, builder);
    };

    private static final SuggestionProvider<CommandSourceStack> PENDING_REQUESTS = (ctx, builder) -> {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) return builder.buildFuture();
        AllyComponent comp = player.getData(ModAttachments.ALLY_COMPONENT.get());
        List<String> names = comp.requests().stream().map(AllyComponent.AllyInfo::playerName).toList();
        return SharedSuggestionProvider.suggest(names, builder);
    };

    // ---------- Commands ----------

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("ally")
                .then(Commands.literal("add")
                    .then(Commands.argument("player", StringArgumentType.word())
                        .suggests(KNOWN_PLAYERS)
                        .executes(ctx -> add(ctx.getSource(), StringArgumentType.getString(ctx, "player")))))
                .then(Commands.literal("requests")
                    .executes(ctx -> listRequests(ctx.getSource())))
                .then(Commands.literal("accept")
                    .then(Commands.argument("player", StringArgumentType.word())
                        .suggests(PENDING_REQUESTS)
                        .executes(ctx -> accept(ctx.getSource(), StringArgumentType.getString(ctx, "player")))))
        );
    }

    private static int add(CommandSourceStack source, String name) {
        ServerPlayer sender = source.getPlayer();
        if (sender == null) return 0;
        MinecraftServer server = source.getServer();

        UUID targetUuid = knownPlayers(server).get(name);
        if (targetUuid == null) {
            source.sendFailure(Component.literal("No player named " + name + " has played on this server."));
            return 0;
        }
        if (sender.getUUID().equals(targetUuid)) {
            source.sendFailure(Component.literal("You can't ally yourself."));
            return 0;
        }
        if (AllyUtil.isAlly(sender, targetUuid)) {
            source.sendFailure(Component.literal("You are already allied with " + name + "."));
            return 0;
        }

        // If they already asked you, adding them back accepts (only possible when they're online)
        AllyComponent mine = sender.getData(ModAttachments.ALLY_COMPONENT.get());
        boolean theyAskedMe = mine.requests().stream().anyMatch(r -> r.uuid().equals(targetUuid));
        ServerPlayer online = server.getPlayerList().getPlayer(targetUuid);

        if (theyAskedMe && online != null) {
            RequestTimes.get(server).remove(sender.getUUID(), targetUuid);
            AllyUtil.acceptAllyRequest(sender, targetUuid);
            return 1;
        }

        if (online != null) {
            AllyComponent theirs = online.getData(ModAttachments.ALLY_COMPONENT.get());
            if (theirs.requests().stream().anyMatch(r -> r.uuid().equals(sender.getUUID()))) {
                source.sendFailure(Component.literal("You already sent " + name + " a request."));
                return 0;
            }
            AllyUtil.sendAllyRequest(sender, online);
            RequestTimes.get(server).touch(targetUuid, sender.getUUID());
            sender.sendSystemMessage(Component.literal("Ally request sent to " + name + ".")
                .withStyle(ChatFormatting.GREEN));
            return 1;
        }

        // Offline: store it until they log in
        PendingRequests pending = PendingRequests.get(server);
        if (pending.has(targetUuid, sender.getUUID())) {
            source.sendFailure(Component.literal("You already sent " + name + " a request."));
            return 0;
        }
        pending.add(targetUuid, sender.getUUID(), sender.getName().getString());
        RequestTimes.get(server).touch(targetUuid, sender.getUUID());
        sender.sendSystemMessage(Component.literal(name + " is offline. They will get your request when they log in.")
            .withStyle(ChatFormatting.GREEN));
        return 1;
    }

    private static int listRequests(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;

        AllyComponent comp = player.getData(ModAttachments.ALLY_COMPONENT.get());
        if (comp.requests().isEmpty()) {
            player.sendSystemMessage(Component.literal("You have no pending ally requests.")
                .withStyle(ChatFormatting.GRAY));
            return 1;
        }

        player.sendSystemMessage(Component.literal("Pending ally requests (" + comp.requests().size() + "):")
            .withStyle(ChatFormatting.AQUA));
        for (AllyComponent.AllyInfo r : comp.requests()) {
            player.sendSystemMessage(Component.literal("  - " + r.playerName() + "  (/ally accept " + r.playerName() + ")")
                .withStyle(ChatFormatting.WHITE));
        }
        return 1;
    }

    private static int accept(CommandSourceStack source, String name) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;

        AllyComponent comp = player.getData(ModAttachments.ALLY_COMPONENT.get());
        AllyComponent.AllyInfo request = comp.requests().stream()
            .filter(r -> r.playerName().equalsIgnoreCase(name))
            .findFirst().orElse(null);

        if (request == null) {
            source.sendFailure(Component.literal("No pending ally request from " + name + "."));
            return 0;
        }
        if (source.getServer().getPlayerList().getPlayer(request.uuid()) == null) {
            source.sendFailure(Component.literal(request.playerName() + " is offline. Accept once they are online."));
            return 0;
        }

        RequestTimes.get(source.getServer()).remove(player.getUUID(), request.uuid());
        AllyUtil.acceptAllyRequest(player, request.uuid());
        return 1;
    }

    // ---------- Expiry ----------

    private static void expireFor(ServerPlayer player, RequestTimes times) {
        AllyComponent comp = player.getData(ModAttachments.ALLY_COMPONENT.get());
        Set<UUID> valid = new HashSet<>();

        for (AllyComponent.AllyInfo r : new ArrayList<>(comp.requests())) {
            times.stampIfMissing(player.getUUID(), r.uuid());
            if (times.isExpired(player.getUUID(), r.uuid())) {
                AllyUtil.declineAllyRequest(player, r.uuid());
                times.remove(player.getUUID(), r.uuid());
                player.sendSystemMessage(Component.literal("The ally request from " + r.playerName()
                    + " expired.").withStyle(ChatFormatting.GRAY));
            } else {
                valid.add(r.uuid());
            }
        }
        times.retainOnly(player.getUUID(), valid);
    }

    private static void sweep(MinecraftServer server) {
        RequestTimes times = RequestTimes.get(server);
        PendingRequests pending = PendingRequests.get(server);

        // Requests stored for offline players
        for (Map.Entry<UUID, Map<UUID, String>> target : new ArrayList<>(pending.all().entrySet())) {
            for (UUID requester : new ArrayList<>(target.getValue().keySet())) {
                times.stampIfMissing(target.getKey(), requester);
                if (times.isExpired(target.getKey(), requester)) {
                    pending.remove(target.getKey(), requester);
                    times.remove(target.getKey(), requester);
                }
            }
        }

        // Requests sitting in online players' lists
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            expireFor(p, times);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        // Once a minute
        if (event.getServer().getTickCount() % 1200 == 0) {
            sweep(event.getServer());
        }
    }

    // ---------- Deliver stored requests on login ----------

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        // Drop expired offline requests first, then deliver what's left
        sweep(player.server);

        Map<UUID, String> waiting = PendingRequests.get(player.server).take(player.getUUID());
        AllyComponent comp = player.getData(ModAttachments.ALLY_COMPONENT.get());

        if (waiting != null && !waiting.isEmpty()) {
            for (Map.Entry<UUID, String> e : waiting.entrySet()) {
                comp = comp.addRequest(e.getKey(), e.getValue(), true);
            }
            player.setData(ModAttachments.ALLY_COMPONENT.get(), comp);
            AllyUtil.syncAllyData(player);
        }

        int total = comp.requests().size();
        if (total > 0) {
            player.sendSystemMessage(Component.literal("You have " + total + " pending ally request"
                + (total == 1 ? "" : "s") + ". Use /ally requests to check. They expire after 24 hours.")
                .withStyle(ChatFormatting.AQUA));
        }
    }
}