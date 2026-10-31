package com.green.lotmcraftfixes;

import com.mojang.authlib.GameProfile;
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

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

@EventBusSubscriber(modid = LotmcraftFixes.MODID)
public class AllyAddCommand {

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

        AllyUtil.acceptAllyRequest(player, request.uuid());
        return 1;
    }

    // ---------- Deliver stored requests on login ----------

        @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        // Move requests stored while they were offline into their normal request list
        Map<UUID, String> waiting = PendingRequests.get(player.server).take(player.getUUID());
        AllyComponent comp = player.getData(ModAttachments.ALLY_COMPONENT.get());

        if (waiting != null && !waiting.isEmpty()) {
            for (Map.Entry<UUID, String> e : waiting.entrySet()) {
                comp = comp.addRequest(e.getKey(), e.getValue(), true);
            }
            player.setData(ModAttachments.ALLY_COMPONENT.get(), comp);
            AllyUtil.syncAllyData(player);
        }

        // Tell them about ALL pending requests, not just the stored ones
        int total = comp.requests().size();
        if (total > 0) {
            player.sendSystemMessage(Component.literal("You have " + total + " pending ally request"
                + (total == 1 ? "" : "s") + ". Use /ally requests to check.")
                .withStyle(ChatFormatting.AQUA));
        }
    }
}