package com.green.lotmcraftfixes.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * The Fixes page's navigation buttons, drawn in the Introspect menu's brass colours:
 * the three category tabs, the Back button, and one row per pathway on the Pathways tab.
 */
public class FixesNavButton extends Button {
    public enum Style { TAB, BACK, PATHWAY }

    private final Style style;
    private final boolean selected;
    private final int nameColor;
    private final String detail;

    private FixesNavButton(int x, int y, int w, int h, String label, Style style, boolean selected, int nameColor, String detail, OnPress press) {
        super(x, y, w, h, Component.literal(label), press, DEFAULT_NARRATION);
        this.style = style;
        this.selected = selected;
        this.nameColor = nameColor;
        this.detail = detail;
    }

    public static FixesNavButton tab(int x, int y, int w, String label, boolean selected, OnPress press) {
        return new FixesNavButton(x, y, w, 14, label, Style.TAB, selected, 0, "", press);
    }

    public static FixesNavButton back(int x, int y, OnPress press) {
        return new FixesNavButton(x, y, 40, 14, "< Back", Style.BACK, false, 0, "", press);
    }

    /** A pathway on the Pathways tab: its name in the pathway's colour, and how many changes it has. */
    public static FixesNavButton pathway(int x, int y, int w, String name, int color, int count, OnPress press) {
        return new FixesNavButton(x, y, w, 16, name, Style.PATHWAY, false, color, count + (count == 1 ? " change" : " changes"), press);
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Font font = Minecraft.getInstance().font;
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        boolean hover = isHoveredOrFocused();
        switch (style) {
            case TAB, BACK -> {
                int fill = selected ? 0x66C8A060 : (hover ? 0x33FFE6B0 : 0x33000000);
                int edge = selected ? 0xFFC8A060 : 0xFF6E655A;
                g.fill(x, y, x + w, y + h, fill);
                g.renderOutline(x, y, w, h, edge);
                int text = selected ? 0xFFFFE6B0 : (hover ? 0xFFE0D6C2 : 0xFFB8AD9A);
                g.drawCenteredString(font, getMessage(), x + w / 2, y + (h - 8) / 2, text);
            }
            case PATHWAY -> {
                if (hover) g.fill(x, y, x + w, y + h, 0x22FFE6B0);
                g.fill(x, y + 3, x + 2, y + h - 3, nameColor);
                g.drawString(font, getMessage(), x + 6, y + 4, nameColor, true);
                String right = detail + "  >";
                g.drawString(font, right, x + w - 3 - font.width(right), y + 4, 0xFF9A8F7E, false);
            }
        }
    }
}
