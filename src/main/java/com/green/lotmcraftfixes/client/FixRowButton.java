package com.green.lotmcraftfixes.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** One row of the Fixes panel, a name with LOTMCraft's brass lever on the right. */
public class FixRowButton extends Button {
    private final FixesPanel.Fix fix;
    private final ResourceLocation leverOn;
    private final ResourceLocation leverOff;

    public FixRowButton(int x, int y, int width, FixesPanel.Fix fix, ResourceLocation leverOn, ResourceLocation leverOff, OnPress onPress) {
        super(x, y, width, 16, Component.literal(fix.name()), onPress, DEFAULT_NARRATION);
        this.fix = fix;
        this.leverOn = leverOn;
        this.leverOff = leverOff;
        setTooltip(Tooltip.create(Component.literal(fix.description())));
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Font font = Minecraft.getInstance().font;
        boolean on = FixesPanel.isOn(fix.id());
        if (isHoveredOrFocused()) {
            g.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), 0x22FFE6B0);
        }
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        g.blitSprite(on ? leverOn : leverOff, getX() + getWidth() - 24, getY(), 24, 16);
        int color = on ? 0xFFE0D6C2 : 0xFF7A7064;
        g.drawString(font, fix.name(), getX() + 4, getY() + 4, color, true);
    }
}
