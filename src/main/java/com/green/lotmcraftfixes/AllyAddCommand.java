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
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.List;

@EventBusSubscriber(modid = LotmcraftFixes.MODID)
public class AllyAddCommand {

    // Suggests the names of players who have sent you an ally request
    private static final SuggestionProvider<CommandSourceStack> PENDING_REQUESTS = (ctx, builder) -> {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) return builder.buildFuture();
        AllyComponent comp = player.getData(ModAttachments.ALLY_COMPONENT.get());
        List<String> names = comp.requests().stream().map(AllyComponent.AllyInfo::playerName).toList();
        return SharedSuggestionProvider.suggest(names, builder);
    };

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("ally")
                .then(Commands.literal("add")
                    .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> add(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("accept")
                    .then(Commands.argument("player", StringArgumentType.word())
                        .suggests(PENDING_REQUESTS)
                        .executes(ctx -> accept(ctx.getSource(), StringArgumentType.getString(ctx, "player")))))
        );
    }

    private static int add(CommandSourceStack source, ServerPlayer target) {
        ServerPlayer sender = source.getPlayer();
        if (sender == null) return 0;

        if (sender.getUUID().equals(target.getUUID())) {
            source.sendFailure(Component.literal("You can't ally yourself."));
            return 0;
        }

        if (AllyUtil.isAlly(sender, target.getUUID())) {
            source.sendFailure(Component.literal("You are already allied with " + target.getName().getString() + "."));
            return 0;
        }

        // If they already asked you, adding them back just accepts
        AllyComponent mine = sender.getData(ModAttachments.ALLY_COMPONENT.get());
        boolean theyAskedMe = mine.requests().stream().anyMatch(r -> r.uuid().equals(target.getUUID()));
        if (theyAskedMe) {
            AllyUtil.acceptAllyRequest(sender, target.getUUID());
            return 1;
        }

        AllyComponent theirs = target.getData(ModAttachments.ALLY_COMPONENT.get());
        boolean alreadyAsked = theirs.requests().stream().anyMatch(r -> r.uuid().equals(sender.getUUID()));
        if (alreadyAsked) {
            source.sendFailure(Component.literal("You already sent " + target.getName().getString() + " a request."));
            return 0;
        }

        AllyUtil.sendAllyRequest(sender, target);
        sender.sendSystemMessage(Component.literal("Ally request sent to " + target.getName().getString() + ".")
            .withStyle(ChatFormatting.GREEN));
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
            source.sendFailure(Component.literal(request.playerName() + " is not online."));
            return 0;
        }

        AllyUtil.acceptAllyRequest(player, request.uuid());
        return 1;
    }
}