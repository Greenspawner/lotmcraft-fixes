package com.green.lotmcraftfixes.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.stream.Collectors;

/**
 * One row of the Fixes page: the change's name, with LOTMCraft's brass lever on the right for
 * changes that can be switched, or "Always on" for those that can't.
 */
public class FixRowButton extends Button {
    private final FixesPanel.Entry entry;
    private final ResourceLocation leverOn;
    private final ResourceLocation leverOff;

    public FixRowButton(int x, int y, int width, FixesPanel.Entry entry, ResourceLocation leverOn, ResourceLocation leverOff) {
        super(x, y, width, 16, Component.literal(entry.name()), b -> FixesPanel.flip(entry), DEFAULT_NARRATION);
        this.entry = entry;
        this.leverOn = leverOn;
        this.leverOff = leverOff;
        String where = entry.general() ? "" : " · " + entry.pathways().stream().map(FixesPanel::pathwayName).collect(Collectors.joining(", "));
        setTooltip(Tooltip.create(Component.literal(entry.category().label + where + "\n" + entry.description()
                + (entry.toggleable() ? "" : "\nAlways on"))));
    }

    @Override
    public void onPress() {
        if (entry.toggleable()) super.onPress();
    }

    @Override
    public void playDownSound(SoundManager manager) {
        if (entry.toggleable()) super.playDownSound(manager);
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Font font = Minecraft.getInstance().font;
        boolean on = FixesPanel.isOn(entry);
        if (isHoveredOrFocused()) {
            g.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), 0x22FFE6B0);
        }
        int rightWidth;
        if (entry.toggleable()) {
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            g.blitSprite(on ? leverOn : leverOff, getX() + getWidth() - 24, getY(), 24, 16);
            rightWidth = 24;
        } else {
            String label = "Always on";
            g.drawString(font, label, getX() + getWidth() - 3 - font.width(label), getY() + 4, 0xFF7E7466, false);
            rightWidth = font.width(label) + 3;
        }
        // Long names are cut short with "..." rather than running into the lever (the tooltip has the rest)
        int room = getWidth() - 4 - rightWidth - 4;
        String name = entry.name();
        if (font.width(name) > room) name = font.plainSubstrByWidth(name, room - font.width("...")).stripTrailing() + "...";
        int color = on ? 0xFFE0D6C2 : 0xFF7A7064;
        g.drawString(font, name, getX() + 4, getY() + 4, color, true);
    }
}
