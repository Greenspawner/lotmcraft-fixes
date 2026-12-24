package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.client.FixRowButton;
import com.green.lotmcraftfixes.client.FixesNavButton;
import com.green.lotmcraftfixes.client.FixesPanel;
import com.green.lotmcraftfixes.client.FixesViewAccess;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import de.jakob.lotm.gui.custom.introspect.IntrospectMenu;
import de.jakob.lotm.gui.custom.introspect.IntrospectScreen;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * The "Fixes" tab in the Beyonder (Introspect) menu replaces the
 * Introspect page itself (sequence, digestion, sanity, passives) with the switches, inside the same
 * brass frame. Clicking Fixes again, or any other tab, brings the normal page back.
 * Shown in singleplayer, or on a server only to operators.
 */
@Mixin(value = IntrospectScreen.class, remap = false)
public abstract class IntrospectFixesPanelMixin extends AbstractContainerScreen<IntrospectMenu> implements FixesViewAccess {

    @Shadow @Final private static ResourceLocation SPR_LEVER_ON;
    @Shadow @Final private static ResourceLocation SPR_LEVER_OFF;
    @Shadow @Final private static ResourceLocation SPR_DIVIDER;

    @Shadow private boolean showAbilities;
    @Shadow private boolean showQuests;
    @Shadow private boolean showActing;
    @Shadow private boolean showAllies;
    @Shadow private boolean showCorruption;
    @Shadow private boolean showCharList;
    @Shadow private boolean showWounds;
    @Shadow private boolean showCodex;
    @Shadow private boolean showFaction;

    @Shadow private void addSideTab(String label, ResourceLocation icon, int yOffset, boolean selected, Button.OnPress press) {}
    @Shadow private void updateButtonPositions() {}
    @Shadow private void heading(GuiGraphics g, Component text, int x, int y) {}
    @Shadow private void drawTitleRule(GuiGraphics g, int x, int y, int w) {}

    @Unique private boolean lotmcraftFixes$showFixes;
    /** 0 = Additions, 1 = Fixes, 2 = Pathways */
    @Unique private int lotmcraftFixes$category;
    /** The pathway page open under the Pathways tab, or null for the list of pathways */
    @Unique private String lotmcraftFixes$pathway;
    @Unique private int lotmcraftFixes$scroll;
    // What the current list looked like when it was laid out, for the scrollbar and mouse wheel
    @Unique private int lotmcraftFixes$listTop;
    @Unique private int lotmcraftFixes$listTotal;
    @Unique private int lotmcraftFixes$listVisible;

    // The page's inner area inside LOTMCraft's frame (the frame is 192 x 249; its contents start 14 in)
    // Level with LOTMCraft's first tab (Abilities) on the other side
    @Unique private static final int lotmcraftFixes$TAB_Y = 10;
    @Unique private static final int lotmcraftFixes$IN_X = 14;
    @Unique private static final int lotmcraftFixes$IN_W = 164;
    @Unique private static final int lotmcraftFixes$CATEGORY_Y = 45;
    @Unique private static final int lotmcraftFixes$LIST_Y = 64;
    @Unique private static final int lotmcraftFixes$LIST_BOTTOM = 217;
    @Unique private static final int lotmcraftFixes$ROW_H = 19;
    @Unique private static final int lotmcraftFixes$SCROLLBAR_W = 6;
    @Unique private static final String[] lotmcraftFixes$CATEGORIES = {"Additions", "Fixes", "Pathways"};

    private IntrospectFixesPanelMixin(IntrospectMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    public boolean lotmcraftFixes$isFixesOpen() {
        return this.lotmcraftFixes$showFixes;
    }

    @Override
    public boolean lotmcraftFixes$scrollFixes(double mouseX, double mouseY, int direction) {
        if (!this.lotmcraftFixes$showFixes) return false;
        int left = this.leftPos + lotmcraftFixes$IN_X;
        int bottom = this.lotmcraftFixes$listTop + Math.max(1, this.lotmcraftFixes$listVisible) * lotmcraftFixes$ROW_H;
        if (mouseX < left || mouseX >= left + lotmcraftFixes$IN_W || mouseY < this.lotmcraftFixes$listTop || mouseY >= bottom) return false;
        int max = Math.max(0, this.lotmcraftFixes$listTotal - this.lotmcraftFixes$listVisible);
        int next = Math.max(0, Math.min(max, this.lotmcraftFixes$scroll + direction));
        if (next != this.lotmcraftFixes$scroll) {
            this.lotmcraftFixes$scroll = next;
            this.updateButtonPositions();
        }
        return true;
    }

    /** Switches to another category or pathway page, starting it at the top. */
    @Unique
    private void lotmcraftFixes$open(int category, String pathway) {
        this.lotmcraftFixes$category = category;
        this.lotmcraftFixes$pathway = pathway;
        this.lotmcraftFixes$scroll = 0;
        this.updateButtonPositions();
    }

    /** Opening any of LOTMCraft's own tabs brings the normal page back. */
    @Inject(method = "togglePanel", at = @At("HEAD"), require = 0)
    private void lotmcraftFixes$closeFixes(CallbackInfo ci) {
        this.lotmcraftFixes$showFixes = false;
    }

    @Inject(method = "updateButtonPositions", at = @At("TAIL"), require = 0)
    private void lotmcraftFixes$addFixesTab(CallbackInfo ci) {
        if (!FixesPanel.canSee()) {
            this.lotmcraftFixes$showFixes = false;
            return;
        }
        // The tab sits on the right of the frame, where LOTMCraft's drawers open. While one of those
        // drawers is open the tab is left out, so it never covers them (the left column stays LOTMCraft's).
        boolean drawerOpen = this.showAbilities || this.showQuests || this.showActing || this.showAllies
                || this.showCorruption || this.showCharList || this.showWounds || this.showCodex || this.showFaction;
        if (!drawerOpen) {
            int before = this.children().size();
            this.addSideTab("Fixes", null, lotmcraftFixes$TAB_Y, this.lotmcraftFixes$showFixes, b -> {
                this.lotmcraftFixes$showFixes = !this.lotmcraftFixes$showFixes;
                this.updateButtonPositions();
            });
            // LOTMCraft builds side tabs for the left column; move this one to the right edge, mirrored
            // (it overlaps the frame by 2 pixels and grows outwards when selected, like the left tabs)
            if (this.children().size() > before && this.children().get(this.children().size() - 1) instanceof AbstractWidget tab) {
                tab.setX(this.leftPos + this.imageWidth - 2);
            }
        }

        if (!this.lotmcraftFixes$showFixes) return;
        int x = this.leftPos + lotmcraftFixes$IN_X;

        // The three category buttons across the top of the page
        int gap = 4;
        int tabW = (lotmcraftFixes$IN_W - gap * 2) / 3;
        for (int i = 0; i < 3; i++) {
            int category = i;
            this.addRenderableWidget(FixesNavButton.tab(x + i * (tabW + gap), this.topPos + lotmcraftFixes$CATEGORY_Y, tabW,
                    lotmcraftFixes$CATEGORIES[i], this.lotmcraftFixes$category == i, b -> this.lotmcraftFixes$open(category, null)));
        }

        int listY = this.topPos + lotmcraftFixes$LIST_Y;
        if (this.lotmcraftFixes$category == 2 && this.lotmcraftFixes$pathway != null) {
            // A pathway's own page: a Back button above its changes (the name is drawn beside it)
            this.addRenderableWidget(FixesNavButton.back(x, listY, b -> this.lotmcraftFixes$open(2, null)));
            listY += 18;
        }

        int visible = Math.max(1, (this.topPos + lotmcraftFixes$LIST_BOTTOM - listY) / lotmcraftFixes$ROW_H);
        int total;
        if (this.lotmcraftFixes$category == 2 && this.lotmcraftFixes$pathway == null) {
            total = FixesPanel.pathways().size();
        } else {
            total = this.lotmcraftFixes$entries().size();
        }
        this.lotmcraftFixes$scroll = Math.max(0, Math.min(this.lotmcraftFixes$scroll, total - visible));
        this.lotmcraftFixes$listTop = listY;
        this.lotmcraftFixes$listTotal = total;
        this.lotmcraftFixes$listVisible = visible;

        // Rows leave room on the right for the scrollbar once there are more than fit
        int rowW = lotmcraftFixes$IN_W - (total > visible ? lotmcraftFixes$SCROLLBAR_W : 0);
        int end = Math.min(total, this.lotmcraftFixes$scroll + visible);
        for (int i = this.lotmcraftFixes$scroll; i < end; i++) {
            int rowY = listY + (i - this.lotmcraftFixes$scroll) * lotmcraftFixes$ROW_H;
            if (this.lotmcraftFixes$category == 2 && this.lotmcraftFixes$pathway == null) {
                String pathway = FixesPanel.pathways().get(i);
                this.addRenderableWidget(FixesNavButton.pathway(x, rowY, rowW, FixesPanel.pathwayName(pathway),
                        FixesPanel.pathwayColor(pathway), FixesPanel.forPathway(pathway).size(), b -> this.lotmcraftFixes$open(2, pathway)));
            } else {
                this.addRenderableWidget(new FixRowButton(x, rowY, rowW, this.lotmcraftFixes$entries().get(i), SPR_LEVER_ON, SPR_LEVER_OFF));
            }
        }
    }

    /** The switches and changes shown on the current page (not used on the list of pathways). */
    @Unique
    private List<FixesPanel.Entry> lotmcraftFixes$entries() {
        return switch (this.lotmcraftFixes$category) {
            case 0 -> FixesPanel.general(true);
            case 1 -> FixesPanel.general(false);
            default -> this.lotmcraftFixes$pathway == null ? List.of() : FixesPanel.forPathway(this.lotmcraftFixes$pathway);
        };
    }

    // ---- hide the normal page while Fixes is open (the frame and cogs stay)

    @WrapWithCondition(method = "renderBg", at = @At(value = "INVOKE", target = "Lde/jakob/lotm/gui/custom/introspect/IntrospectScreen;renderHeader(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"), require = 0)
    private boolean lotmcraftFixes$hideHeader(IntrospectScreen self, GuiGraphics g, int x, int y, float t) {
        return !this.lotmcraftFixes$showFixes;
    }

    @WrapWithCondition(method = "renderBg", at = @At(value = "INVOKE", target = "Lde/jakob/lotm/gui/custom/introspect/IntrospectScreen;renderDigestion(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"), require = 0)
    private boolean lotmcraftFixes$hideDigestion(IntrospectScreen self, GuiGraphics g, int x, int y, float t) {
        return !this.lotmcraftFixes$showFixes;
    }

    @WrapWithCondition(method = "renderBg", at = @At(value = "INVOKE", target = "Lde/jakob/lotm/gui/custom/introspect/IntrospectScreen;renderSanity(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"), require = 0)
    private boolean lotmcraftFixes$hideSanity(IntrospectScreen self, GuiGraphics g, int x, int y, float t) {
        return !this.lotmcraftFixes$showFixes;
    }

    @WrapWithCondition(method = "renderBg", at = @At(value = "INVOKE", target = "Lde/jakob/lotm/gui/custom/introspect/IntrospectScreen;renderCorruptionMeter(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"), require = 0)
    private boolean lotmcraftFixes$hideCorruptionMeter(IntrospectScreen self, GuiGraphics g, int x, int y, float t) {
        return !this.lotmcraftFixes$showFixes;
    }

    @WrapWithCondition(method = "renderBg", at = @At(value = "INVOKE", target = "Lde/jakob/lotm/gui/custom/introspect/IntrospectScreen;renderPassiveSection(Lnet/minecraft/client/gui/GuiGraphics;IIII)V"), require = 0)
    private boolean lotmcraftFixes$hidePassives(IntrospectScreen self, GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        return !this.lotmcraftFixes$showFixes;
    }

    @WrapWithCondition(method = "renderBg", at = @At(value = "INVOKE", target = "Lde/jakob/lotm/gui/custom/introspect/IntrospectScreen;renderBottomRow(Lnet/minecraft/client/gui/GuiGraphics;II)V"), require = 0)
    private boolean lotmcraftFixes$hideBottomRow(IntrospectScreen self, GuiGraphics g, int x, int y) {
        return !this.lotmcraftFixes$showFixes;
    }

    @WrapWithCondition(method = "render", at = @At(value = "INVOKE", target = "Lde/jakob/lotm/gui/custom/introspect/IntrospectScreen;renderCorruptionMeterTooltip(Lnet/minecraft/client/gui/GuiGraphics;II)V"), require = 0)
    private boolean lotmcraftFixes$hideCorruptionTooltip(IntrospectScreen self, GuiGraphics g, int mouseX, int mouseY) {
        return !this.lotmcraftFixes$showFixes;
    }

    // ---- draw the Fixes page inside the frame

    @Inject(method = "renderBg", at = @At("TAIL"), require = 0)
    private void lotmcraftFixes$drawFixesPage(GuiGraphics g, float partialTick, int mouseX, int mouseY, CallbackInfo ci) {
        if (!this.lotmcraftFixes$showFixes) return;
        int x = this.leftPos;
        int y = this.topPos;
        int ix = x + lotmcraftFixes$IN_X;

        this.heading(g, Component.literal("LOTMCraft Fixes"), ix + 2, y + 16);
        String who = Minecraft.getInstance().hasSingleplayerServer() ? "Singleplayer" : "Operator";
        g.drawString(this.font, Component.literal("World settings · " + who).withStyle(ChatFormatting.ITALIC),
                ix + 2, y + 29, 0xFF9A8F7E, false);
        g.blitSprite(SPR_DIVIDER, ix, y + 39, lotmcraftFixes$IN_W, 5);

        // A pathway page's name, beside its Back button
        if (this.lotmcraftFixes$category == 2 && this.lotmcraftFixes$pathway != null) {
            String p = this.lotmcraftFixes$pathway;
            g.drawString(this.font, FixesPanel.pathwayName(p), ix + 46, y + lotmcraftFixes$LIST_Y + 3, FixesPanel.pathwayColor(p), true);
        }

        int listTop = this.lotmcraftFixes$listTop;
        int total = this.lotmcraftFixes$listTotal;
        int visible = this.lotmcraftFixes$listVisible;
        if (total == 0) {
            g.drawCenteredString(this.font, Component.literal("Nothing here yet").withStyle(ChatFormatting.ITALIC),
                    x + this.imageWidth / 2, listTop + 6, 0xFF6E655A);
        } else if (total > visible) {
            // Scrollbar: a dark track with a brass thumb sized to how much of the list is showing
            int trackX = ix + lotmcraftFixes$IN_W - 3;
            int trackH = visible * lotmcraftFixes$ROW_H - 3;
            g.fill(trackX, listTop, trackX + 3, listTop + trackH, 0x55000000);
            int thumbH = Math.max(10, trackH * visible / total);
            int thumbY = listTop + (trackH - thumbH) * this.lotmcraftFixes$scroll / Math.max(1, total - visible);
            g.fill(trackX, thumbY, trackX + 3, thumbY + thumbH, 0xFFC8A060);
        }

        int end = y + lotmcraftFixes$LIST_BOTTOM;
        g.blitSprite(SPR_DIVIDER, ix, end + 2, lotmcraftFixes$IN_W, 5);
        g.drawCenteredString(this.font, Component.literal("Applies to the whole world"),
                x + this.imageWidth / 2, end + 11, 0xFF6E655A);
    }
}
