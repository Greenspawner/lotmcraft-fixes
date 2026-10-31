package com.green.lotmcraftfixes;

import com.mojang.brigadier.arguments.StringArgumentType;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = LotmcraftFixes.MODID)
public class AllyChat {

    private static final Set<UUID> allyChatEnabled = new HashSet<>();

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("ally")
                .then(Commands.literal("chat")
                    .executes(ctx -> toggle(ctx.getSource()))
                    .then(Commands.argument("message", StringArgumentType.greedyString())
                        .executes(ctx -> sendOnce(
                            ctx.getSource(),
                            StringArgumentType.getString(ctx, "message")))))
        );
    }

    private static int toggle(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;

        if (allyChatEnabled.remove(player.getUUID())) {
            player.sendSystemMessage(Component.literal("Ally chat OFF").withStyle(ChatFormatting.RED));
        } else {
            allyChatEnabled.add(player.getUUID());
            player.sendSystemMessage(Component.literal("Ally chat ON. Your messages now go only to your allies.")
                .withStyle(ChatFormatting.GREEN));
        }
        return 1;
    }

    private static int sendOnce(CommandSourceStack source, String message) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        sendToAllies(player, message);
        return 1;
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        if (!allyChatEnabled.contains(player.getUUID())) return;

        event.setCanceled(true);
        sendToAllies(player, event.getRawText());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        allyChatEnabled.remove(event.getEntity().getUUID());
    }

    private static void sendToAllies(ServerPlayer sender, String message) {
        Component line = Component.literal("[Ally] ").withStyle(ChatFormatting.GREEN)
            .append(Component.literal("<" + sender.getName().getString() + "> ").withStyle(ChatFormatting.GRAY))
            .append(Component.literal(message).withStyle(ChatFormatting.WHITE));

        int recipients = 0;

        for (ServerPlayer other : sender.server.getPlayerList().getPlayers()) {
            if (other == sender) continue;

            // Both sides must list each other (guards against one-way leftovers)
            boolean allied = AllyUtil.isAlly(sender, other.getUUID())
                          && AllyUtil.isAlly(other, sender.getUUID());
            if (allied) {
                other.sendSystemMessage(line);
                recipients++;
            }
        }

        sender.sendSystemMessage(line);
        if (recipients == 0) {
            sender.sendSystemMessage(Component.literal("(No allies are online to receive this.)")
                .withStyle(ChatFormatting.DARK_GRAY));
        }

        // Keep a record in the server log for moderation
        sender.server.sendSystemMessage(line);
    }
}