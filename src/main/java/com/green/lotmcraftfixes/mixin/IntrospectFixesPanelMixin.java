package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.client.FixRowButton;
import com.green.lotmcraftfixes.client.FixesPanel;
import de.jakob.lotm.gui.custom.introspect.IntrospectMenu;
import de.jakob.lotm.gui.custom.introspect.IntrospectScreen;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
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

/**
 * A "Fixes" tab in the Beyonder (Introspect) menu that opens a drawer of
 * switches for LOTMCraft Fixes. Shown in singleplayer, or on a server only to operators.
 */
@Mixin(value = IntrospectScreen.class, remap = false)
public abstract class IntrospectFixesPanelMixin extends AbstractContainerScreen<IntrospectMenu> {

    @Shadow @Final private static ResourceLocation SPR_LEVER_ON;
    @Shadow @Final private static ResourceLocation SPR_LEVER_OFF;

    @Shadow private boolean showAbilities;
    @Shadow private boolean showQuests;
    @Shadow private boolean showActing;
    @Shadow private boolean showAllies;
    @Shadow private boolean showCorruption;
    @Shadow private boolean showCharList;
    @Shadow private boolean showWounds;

    @Shadow private void addSideTab(String label, ResourceLocation icon, int yOffset, boolean selected, Button.OnPress press) {}
    @Shadow private void updateButtonPositions() {}
    @Shadow private void drawDrawer(GuiGraphics g, int x, int y, int w, int h) {}
    @Shadow private void heading(GuiGraphics g, Component text, int x, int y) {}
    @Shadow private void drawTitleRule(GuiGraphics g, int x, int y, int w) {}

    @Unique private boolean lotmcraftFixes$showFixes;

    @Unique private static final int lotmcraftFixes$PANEL_W = 162;
    @Unique private static final int lotmcraftFixes$ROW_H = 18;
    @Unique private static final int lotmcraftFixes$TOP = 34;

    private IntrospectFixesPanelMixin(IntrospectMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    /** Opening any of LOTMCraft's own panels closes the Fixes panel. */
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
        // Next free slot below "Allies" (LOTMCraft's tabs are 25 pixels apart, Allies is at 185)
        this.addSideTab("Fixes", null, 210, this.lotmcraftFixes$showFixes, b -> {
            boolean open = !this.lotmcraftFixes$showFixes;
            this.showAbilities = this.showQuests = this.showActing = this.showAllies = false;
            this.showCorruption = this.showCharList = this.showWounds = false;
            this.lotmcraftFixes$showFixes = open;
            this.updateButtonPositions();
        });

        if (!this.lotmcraftFixes$showFixes) return;
        int px = this.leftPos + this.imageWidth + 5;
        int y = this.topPos + lotmcraftFixes$TOP;
        for (FixesPanel.Fix fix : FixesPanel.FIXES) {
            this.addRenderableWidget(new FixRowButton(px + 5, y, lotmcraftFixes$PANEL_W - 10, fix, SPR_LEVER_ON, SPR_LEVER_OFF,
                    b -> FixesPanel.flip(fix.id())));
            y += lotmcraftFixes$ROW_H;
        }
    }

    @Inject(method = "renderBg", at = @At("TAIL"), require = 0)
    private void lotmcraftFixes$drawFixesDrawer(GuiGraphics g, float partialTick, int mouseX, int mouseY, CallbackInfo ci) {
        if (!this.lotmcraftFixes$showFixes) return;
        int px = this.leftPos + this.imageWidth + 5;
        int py = this.topPos;
        int h = lotmcraftFixes$TOP + FixesPanel.FIXES.size() * lotmcraftFixes$ROW_H + 18;
        this.drawDrawer(g, px, py, lotmcraftFixes$PANEL_W, h);
        this.heading(g, Component.literal("LOTMCraft Fixes"), px + 5, py + 5);
        this.drawTitleRule(g, px, py, lotmcraftFixes$PANEL_W);
        String who = Minecraft.getInstance().hasSingleplayerServer() ? "Singleplayer" : "Operator";
        g.drawString(this.font, Component.literal("World · " + who).withStyle(ChatFormatting.ITALIC),
                px + 6, py + 20, 0xFF9A8F7E, false);
        g.drawString(this.font, Component.literal("Applies to the whole world"),
                px + 6, py + h - 13, 0xFF6E655A, false);
    }
}
