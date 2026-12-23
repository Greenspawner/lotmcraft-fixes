package com.green.lotmcraftfixes.stacking;

import com.green.lotmcraftfixes.LotmcraftFixes;
import com.green.lotmcraftfixes.client.StackPromptScreen;
import com.green.lotmcraftfixes.settings.FixSettings;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.util.BeyonderData;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Asks before a characteristic is taken in. Right-clicking one opens a popup instead of consuming it; clicking
 * Yes sends the request back, and the server then runs LOTMCraft's own use code, which checks every requirement
 * again. Nothing the client sends is trusted beyond "yes, the characteristic in this hand".
 */
public final class StackPrompt {
    private StackPrompt() {}

    /** What taking the characteristic in would do, following LOTMCraft's PathwayConflicts. */
    public enum Kind { STACK, CORRUPTING, FOREIGN, FATAL }

    /** The player whose confirmed use is running right now, on the server thread. */
    private static ServerPlayer confirming;

    /** Called when a characteristic is used on the server. True if the popup was shown instead. */
    public static boolean intercept(ServerPlayer player, InteractionHand hand, BeyonderCharacteristicItem item) {
        if (confirming == player || !FixSettings.isOn(FixSettings.STACK_PROMPT) || !BeyonderData.isBeyonder(player)) return false;
        PacketDistributor.sendToPlayer(player, describe(player, hand, item));
        return true;
    }

    public static OpenPayload describe(ServerPlayer player, InteractionHand hand, BeyonderCharacteristicItem item) {
        int sequence = item.getSequence();
        int[] stacks = BeyonderData.getCharStacks(player);
        int current = sequence >= 0 && sequence < stacks.length ? stacks[sequence] : 0;
        return new OpenPayload(hand == InteractionHand.MAIN_HAND, StackRules.kind(player, item.getPathway(), sequence).ordinal(),
                BeyonderData.getSequence(player), current, BeyonderData.getDigestionProgress(player));
    }

    /** The player clicked Yes. */
    public static boolean confirm(ServerPlayer player, InteractionHand hand, String pathway, int sequence) {
        ItemStack stack = player.getItemInHand(hand);
        // The hand may have changed while the popup was open; only ever use the characteristic they were asked about
        if (!player.isAlive() || player.isSpectator() || !(stack.getItem() instanceof BeyonderCharacteristicItem item)
                || item.getSequence() != sequence || !item.getPathway().equals(pathway)) {
            return false;
        }
        Component name = stack.getHoverName();
        Kind kind = StackRules.kind(player, pathway, sequence);
        InteractionResultHolder<ItemStack> result;
        confirming = player;
        try {
            result = item.use(player.level(), player, hand);
        } finally {
            confirming = null;
        }
        boolean taken = result.getResult().consumesAction();
        if (player.isAlive()) {
            Component message = !taken
                    ? Component.translatable("stacking.lotmcraft_fixes.failed").withStyle(ChatFormatting.RED)
                    : kind == Kind.STACK
                    ? Component.translatable("stacking.lotmcraft_fixes.stacked", sequence, BeyonderData.getCharStacks(player)[sequence]).withStyle(ChatFormatting.GOLD)
                    : Component.translatable("stacking.lotmcraft_fixes.taken", name).withStyle(ChatFormatting.GOLD);
            player.displayClientMessage(message, true);
        }
        return taken;
    }

    // ---------------------------------------------------------------- network

    public static void init(IEventBus modBus) {
        modBus.addListener(StackPrompt::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToClient(OpenPayload.TYPE, OpenPayload.CODEC,
                (payload, context) -> context.enqueueWork(() -> StackPromptScreen.open(payload)));
        registrar.playToServer(ConfirmPayload.TYPE, ConfirmPayload.CODEC, StackPrompt::handleConfirm);
    }

    private static void handleConfirm(ConfirmPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                confirm(player, payload.mainHand() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, payload.pathway(), payload.sequence());
            }
        });
    }

    public record OpenPayload(boolean mainHand, int kind, int ownSequence, int stacks, float digestion) implements CustomPacketPayload {
        public static final Type<OpenPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(LotmcraftFixes.MODID, "open_stack_prompt"));
        public static final StreamCodec<ByteBuf, OpenPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, OpenPayload::mainHand, ByteBufCodecs.VAR_INT, OpenPayload::kind,
                ByteBufCodecs.VAR_INT, OpenPayload::ownSequence, ByteBufCodecs.VAR_INT, OpenPayload::stacks,
                ByteBufCodecs.FLOAT, OpenPayload::digestion, OpenPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ConfirmPayload(boolean mainHand, String pathway, int sequence) implements CustomPacketPayload {
        public static final Type<ConfirmPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(LotmcraftFixes.MODID, "confirm_stack"));
        public static final StreamCodec<ByteBuf, ConfirmPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, ConfirmPayload::mainHand, ByteBufCodecs.STRING_UTF8, ConfirmPayload::pathway,
                ByteBufCodecs.VAR_INT, ConfirmPayload::sequence, ConfirmPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
