package com.green.lotmcraftfixes;

import com.green.lotmcraftfixes.mixin.CharacteristicTrackerAccessor;
import com.green.lotmcraftfixes.mixin.ConvergenceHuntAccessor;
import com.green.lotmcraftfixes.settings.FixSettings;
import de.jakob.lotm.addons.beyonderLawOfConvergence.CharacteristicTracker;
import de.jakob.lotm.addons.beyonderLawOfConvergence.ConvergenceHunt;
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

/**
 * /convergencetimer: shows players their own convergence cooldown, or the hunt they are on.
 * It has its own name because LOTMCraft has an operator-only /convergence command.
 */
@EventBusSubscriber(modid = LotmcraftFixes.MODID)
public final class ConvergenceTimerCommand {
    /** From LOTMCraft's ConvergenceHunt: when a hunt narrows down to an area, and how long to stay in it. */
    private static final int AREA_TICKS = 72000;
    private static final int EXACT_TICKS = 24000;

    private ConvergenceTimerCommand() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("convergencetimer")
                .executes(ctx -> showTimer(ctx.getSource().getPlayerOrException())));
    }

    private static int showTimer(ServerPlayer player) {
        if (!FixSettings.isOn(FixSettings.CONVERGENCE_TIMER)) {
            send(player, "The /convergencetimer command is disabled in this world.", ChatFormatting.RED);
            return 0;
        }
        if (!BeyonderData.isBeyonder(player)) {
            send(player, "Only Beyonders have a convergence timer.", ChatFormatting.RED);
            return 0;
        }

        ConvergenceHunt.Hunt hunt = ((CharacteristicTrackerAccessor) CharacteristicTracker.get(player.server))
                .lotmcraftFixes$hunts().get(player.getUUID());
        if (hunt != null) {
            showHunt(player, (ConvergenceHuntAccessor) (Object) hunt);
            return 1;
        }

        // Match LOTMCraft's ConvergenceEvent
        int cooldownSeconds = switch (BeyonderData.getSequence(player, false, true)) {
            case 9, 8, 7 -> Config.CONVERGENCE_TIME_LOW_SEQUENCES.get();
            case 6, 5 -> Config.CONVERGENCE_TIME_MID_SEQUENCES.get();
            case 4, 3, 2, 1, 0 -> Config.CONVERGENCE_TIME_HIGH_SEQUENCES.get();
            default -> 0;
        };
        long remaining = cooldownSeconds * 20L - player.getData(ModAttachments.BEYONDER_COMPONENT).getConvergenceTimer();
        boolean paused = player.level().dimension() != Level.OVERWORLD;
        if (remaining > 0) {
            send(player, "Convergence cooldown: " + time(remaining) + " remaining."
                    + (paused ? " Paused outside the Overworld." : ""), ChatFormatting.YELLOW);
        } else {
            send(player, paused
                    ? "Convergence is ready. It resumes when you return to the Overworld."
                    : "Convergence is active. A Beyonder may appear at any moment.", ChatFormatting.RED);
        }
        send(player, "No hunt is going on.", ChatFormatting.GRAY);
        return 1;
    }

    /** Only says how far along the hunt is. What is hunted and where stays up to LOTMCraft's own hints. */
    private static void showHunt(ServerPlayer player, ConvergenceHuntAccessor hunt) {
        send(player, "A convergence hunt is going on. You have been hunting for " + time(hunt.lotmcraftFixes$ticks()) + ".",
                ChatFormatting.LIGHT_PURPLE);
        long untilArea = AREA_TICKS - hunt.lotmcraftFixes$ticks();
        String progress;
        if (hunt.lotmcraftFixes$exact()) {
            progress = "You know the exact location.";
        } else if (hunt.lotmcraftFixes$rangeSeen()) {
            progress = "Stay inside the area for " + time(Math.max(0, EXACT_TICKS - hunt.lotmcraftFixes$inRange())) + " to learn the exact location.";
        } else if (hunt.lotmcraftFixes$ranged()) {
            progress = "The area is known. Get closer to the source to see it.";
        } else if (untilArea > 0) {
            progress = "The search narrows down to an area in " + time(untilArea) + ".";
        } else {
            progress = "The search narrows down to an area once you are in the same world as the source.";
        }
        send(player, progress, ChatFormatting.LIGHT_PURPLE);
        send(player, "Your cooldown restarts when the hunt ends.", ChatFormatting.GRAY);
    }

    private static String time(long ticks) {
        long seconds = Math.ceilDiv(ticks, 20L);
        return seconds / 60 + "m " + seconds % 60 + "s";
    }

    private static void send(ServerPlayer player, String text, ChatFormatting color) {
        player.sendSystemMessage(Component.literal(text).withStyle(color));
    }
}
