package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.client.FixRowButton;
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

    @Shadow private void addSideTab(String label, ResourceLocation icon, int yOffset, boolean selected, Button.OnPress press) {}
    @Shadow private void updateButtonPositions() {}
    @Shadow private void heading(GuiGraphics g, Component text, int x, int y) {}
    @Shadow private void drawTitleRule(GuiGraphics g, int x, int y, int w) {}

    @Unique private boolean lotmcraftFixes$showFixes;

    // The page's inner area inside LOTMCraft's frame (the frame is 192 x 249; its contents start 14 in)
    // Level with LOTMCraft's first tab (Abilities) on the other side
    @Unique private static final int lotmcraftFixes$TAB_Y = 10;
    @Unique private static final int lotmcraftFixes$IN_X = 14;
    @Unique private static final int lotmcraftFixes$IN_W = 164;
    @Unique private static final int lotmcraftFixes$ROWS_Y = 46;
    @Unique private static final int lotmcraftFixes$ROW_H = 19;

    private IntrospectFixesPanelMixin(IntrospectMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    public boolean lotmcraftFixes$isFixesOpen() {
        return this.lotmcraftFixes$showFixes;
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
                || this.showCorruption || this.showCharList || this.showWounds;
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
        int y = this.topPos + lotmcraftFixes$ROWS_Y;
        for (FixesPanel.Fix fix : FixesPanel.FIXES) {
            this.addRenderableWidget(new FixRowButton(x, y, lotmcraftFixes$IN_W, fix, SPR_LEVER_ON, SPR_LEVER_OFF,
                    b -> FixesPanel.flip(fix.id())));
            y += lotmcraftFixes$ROW_H;
        }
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

        int end = y + lotmcraftFixes$ROWS_Y + FixesPanel.FIXES.size() * lotmcraftFixes$ROW_H;
        g.blitSprite(SPR_DIVIDER, ix, end + 2, lotmcraftFixes$IN_W, 5);
        g.drawCenteredString(this.font, Component.literal("Applies to the whole world"),
                x + this.imageWidth / 2, end + 11, 0xFF6E655A);
    }
}
