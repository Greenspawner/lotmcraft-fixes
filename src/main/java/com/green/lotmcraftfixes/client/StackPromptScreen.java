package com.green.lotmcraftfixes.client;

import com.green.lotmcraftfixes.stacking.StackPrompt;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * "Take in this characteristic?", drawn with the Introspect menu's own sprites. Lists what is required and
 * whether it is met; Yes only works when everything is. The server checks it all again.
 */
public class StackPromptScreen extends Screen {
    private static final ResourceLocation FRAME = sprite("frame"), DIVIDER = sprite("divider"), SLOT = sprite("slot_idle");
    private static final int W = 220, PAD = 14;
    private static final int HEADING = 0xFFF4D58A, BODY = 0xFFD8D0BC, DIM = 0xFF9A8F7E, GREEN = 0xFF6FD66A, RED = 0xFFFF6B6B;

    private record Requirement(Component text, boolean met) {}

    private final StackPrompt.OpenPayload info;
    private final ItemStack stack;
    private final String pathway;
    private final int sequence;
    private final List<Requirement> requirements = new ArrayList<>();
    private List<FormattedCharSequence> title = List.of(), notes = List.of();
    private int left, top, height0;

    private static ResourceLocation sprite(String name) {
        return ResourceLocation.fromNamespaceAndPath("lotmcraft", "introspect/" + name);
    }

    public static void open(StackPrompt.OpenPayload info) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        ItemStack held = mc.player.getItemInHand(info.mainHand() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
        if (held.getItem() instanceof BeyonderCharacteristicItem item) mc.setScreen(new StackPromptScreen(info, held.copy(), item));
    }

    private StackPromptScreen(StackPrompt.OpenPayload info, ItemStack stack, BeyonderCharacteristicItem item) {
        super(Component.translatable("stacking.lotmcraft_fixes.title"));
        this.info = info;
        this.stack = stack;
        this.pathway = item.getPathway();
        this.sequence = item.getSequence();
        // Rounded down, so 99.9% never reads as a met 100%
        requirements.add(new Requirement(Component.translatable("stacking.lotmcraft_fixes.need_digestion",
                (int) Math.min(100, Math.floor(info.digestion() * 100))), info.digestion() >= 1.0F));
        requirements.add(new Requirement(Component.translatable("stacking.lotmcraft_fixes.need_sequence", info.ownSequence()),
                sequence >= info.ownSequence() && sequence >= 1));
    }

    private boolean allMet() {
        return requirements.stream().allMatch(Requirement::met);
    }

    private StackPrompt.Kind kind() {
        return StackPrompt.Kind.values()[Math.clamp(info.kind(), 0, StackPrompt.Kind.values().length - 1)];
    }

    @Override
    protected void init() {
        title = font.split(stack.getHoverName(), W - PAD * 2 - 26);
        Component note = kind() == StackPrompt.Kind.STACK
                ? Component.translatable("stacking.lotmcraft_fixes.effect.stack", sequence, info.stacks(), info.stacks() + 1)
                : Component.translatable("stacking.lotmcraft_fixes.effect." + kind().name().toLowerCase(java.util.Locale.ROOT));
        notes = font.split(note, W - PAD * 2);
        height0 = 38 + Math.max(20, title.size() * 10) + 12 + requirements.size() * 12 + 6 + notes.size() * 10 + 10 + 18 + PAD;
        left = (width - W) / 2;
        top = (height - height0) / 2;
        int by = top + height0 - PAD - 18, bw = (W - PAD * 2 - 8) / 2;
        PromptButton yes = new PromptButton(left + PAD, by, bw, Component.translatable("gui.yes"), b -> accept());
        yes.active = allMet();
        addRenderableWidget(yes);
        addRenderableWidget(new PromptButton(left + PAD + bw + 8, by, bw, Component.translatable("gui.no"), b -> onClose()));
    }

    private void accept() {
        PacketDistributor.sendToServer(new StackPrompt.ConfirmPayload(info.mainHand(), pathway, sequence));
        onClose();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(g);
        g.fill(left + 4, top + 4, left + W - 4, top + height0 - 4, 0xF0161210);
        g.blitSprite(FRAME, left, top, W, height0);

        g.drawCenteredString(font, getTitle(), left + W / 2, top + PAD, HEADING);
        g.blitSprite(DIVIDER, left + PAD, top + PAD + 12, W - PAD * 2, 5);

        int y = top + 38;
        g.blitSprite(SLOT, left + PAD, y - 1, 20, 20);
        g.renderItem(stack, left + PAD + 2, y + 1);
        int ty = y + Math.max(0, (20 - title.size() * 10) / 2);
        for (FormattedCharSequence line : title) {
            g.drawString(font, line, left + PAD + 26, ty, FixesPanel.pathwayColor(pathway), true);
            ty += 10;
        }
        y += Math.max(20, title.size() * 10) + 12;
        for (Requirement r : requirements) {
            g.drawString(font, r.met() ? "\u2714" : "\u2718", left + PAD, y, r.met() ? GREEN : RED, true);
            g.drawString(font, r.text(), left + PAD + 12, y, r.met() ? BODY : RED, true);
            y += 12;
        }
        y += 6;
        int noteColor = switch (kind()) {
            case STACK -> DIM;
            case CORRUPTING -> HEADING;
            case FOREIGN, FATAL -> RED;
        };
        for (FormattedCharSequence line : notes) {
            g.drawString(font, line, left + PAD, y, noteColor, true);
            y += 10;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static final class PromptButton extends Button {
        private static final ResourceLocation IDLE = sprite("mini_btn_idle"), HOVER = sprite("mini_btn_hover"), OFF = sprite("mini_btn_disabled");

        PromptButton(int x, int y, int w, Component label, OnPress press) {
            super(x, y, w, 18, label, press, DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            g.blitSprite(!active ? OFF : isHoveredOrFocused() ? HOVER : IDLE, getX(), getY(), getWidth(), getHeight());
            g.drawCenteredString(Minecraft.getInstance().font, getMessage(), getX() + getWidth() / 2, getY() + 5,
                    active ? (isHoveredOrFocused() ? 0xFFFFE6B0 : 0xFFE0D6C2) : 0xFF6E655A);
        }
    }
}
