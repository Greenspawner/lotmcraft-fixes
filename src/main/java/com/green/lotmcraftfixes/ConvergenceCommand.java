package com.green.lotmcraftfixes;

import com.green.lotmcraftfixes.settings.FixSettings;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.Config;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = LotmcraftFixes.MODID)
public final class ConvergenceCommand {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("convergence")
                .executes(ctx -> showTimer(ctx.getSource().getPlayerOrException())));
    }

    private static int showTimer(ServerPlayer player) {
        if (!FixSettings.isOn(FixSettings.CONVERGENCE_TIMER)) {
            player.sendSystemMessage(Component.literal("The /convergence command is disabled in this world.")
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        if (!BeyonderData.isBeyonder(player)) {
            player.sendSystemMessage(Component.literal("Only Beyonders have a convergence timer.")
                    .withStyle(ChatFormatting.RED));
            return 0;
        }

        // Match LotMCraft's ConvergenceEvent. The cooldown only gates random spawn attempts.
        int cooldownSeconds = switch (BeyonderData.getSequence(player)) {
            case 9, 8, 7 -> Config.CONVERGENCE_TIME_LOW_SEQUENCES.get();
            case 6, 5 -> Config.CONVERGENCE_TIME_MID_SEQUENCES.get();
            case 4, 3, 2, 1, 0 -> Config.CONVERGENCE_TIME_HIGH_SEQUENCES.get();
            default -> 0;
        };
        int elapsedTicks = player.getData(ModAttachments.BEYONDER_COMPONENT).getConvergenceTimer();
        long remaining = Math.ceilDiv(cooldownSeconds * 20L - elapsedTicks, 20);
        boolean paused = player.level().dimension() != Level.OVERWORLD;
        if (remaining > 0) {
            String time = remaining / 60 + "m " + remaining % 60 + "s";
            player.sendSystemMessage(Component.literal("Convergence cooldown: " + time + " remaining."
                    + (paused ? " Paused outside the Overworld." : "")).withStyle(ChatFormatting.YELLOW));
        } else {
            player.sendSystemMessage(Component.literal(paused
                    ? "Convergence is ready. Spawns resume when you return to the Overworld."
                    : "Convergence is active. A Beyonder may appear at any moment.").withStyle(ChatFormatting.RED));
        }
        return 1;
    }
}
