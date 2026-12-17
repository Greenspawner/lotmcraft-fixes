package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.client.PassiveScrollAccess;
import com.green.lotmcraftfixes.passives.DisabledPassives;
import com.green.lotmcraftfixes.settings.FixSettings;
import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.gui.custom.introspect.IntrospectScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * LOTMCraft shows passives in a fixed 9 x 2 grid, so passives past the 18th were never shown.
 * This keeps the grid the same size but lets it scroll a row at a time with the mouse wheel,
 * and draws a small "row x/y" indicator with arrows next to the heading when there is more to see.
 *
 * All injections use require = 0: if a LOTMCraft update changes this screen, the grid simply
 * goes back to the original 18-slot behaviour instead of crashing the game.
 */
@Mixin(value = IntrospectScreen.class, remap = false)
public abstract class IntrospectPassiveScrollMixin implements PassiveScrollAccess {

    @Unique private static final int lotmcraftFixes$COLS = 9;
    @Unique private static final int lotmcraftFixes$ROWS = 2;

    @Shadow @Final private List<PassiveAbility> passiveAbilities;
    @Shadow private PassiveAbility hoveredPassive;

    @Unique private int lotmcraftFixes$rowOffset;

    @Unique
    private int lotmcraftFixes$maxOffset() {
        int rows = (this.passiveAbilities.size() + lotmcraftFixes$COLS - 1) / lotmcraftFixes$COLS;
        return Math.max(0, rows - lotmcraftFixes$ROWS);
    }

    @Unique
    private int lotmcraftFixes$indexOffset() {
        // Clamp here too, in case passives were removed while the screen was open
        lotmcraftFixes$rowOffset = Math.max(0, Math.min(lotmcraftFixes$rowOffset, lotmcraftFixes$maxOffset()));
        return lotmcraftFixes$rowOffset * lotmcraftFixes$COLS;
    }

    @Override
    public boolean lotmcraftFixes$scrollPassives(int rows) {
        int old = lotmcraftFixes$rowOffset;
        lotmcraftFixes$rowOffset = Math.max(0, Math.min(old + rows, lotmcraftFixes$maxOffset()));
        return old != lotmcraftFixes$rowOffset;
    }

    @Override
    public boolean lotmcraftFixes$isOverPassives(double mouseX, double mouseY) {
        AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
        int x = self.getGuiLeft();
        int y = self.getGuiTop();
        // From the divider above the "Passive Abilities" heading down to the bottom of the second row
        return mouseX >= x + 14 && mouseX < x + 14 + 164 && mouseY >= y + 161 && mouseY < y + 178 + 2 * 18;
    }

    @Override
    public String lotmcraftFixes$passiveIdAt(double mouseX, double mouseY) {
        AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
        double relX = mouseX - (self.getGuiLeft() + 14);
        double relY = mouseY - (self.getGuiTop() + 178);
        if (relX < 0 || relY < 0) return null;
        int col = (int) (relX / 18);
        int row = (int) (relY / 18);
        if (col >= lotmcraftFixes$COLS || row >= lotmcraftFixes$ROWS) return null;
        int index = lotmcraftFixes$indexOffset() + row * lotmcraftFixes$COLS + col;
        return index < this.passiveAbilities.size() ? this.passiveAbilities.get(index).getId() : null;
    }

    /** List switched-off passives too, so they can be shown (greyed out) and switched back on. */
    @WrapOperation(
            method = "*",
            at = @At(value = "INVOKE", target = "Lde/jakob/lotm/beyonders/abilities/core/PassiveAbilityHandler;getPassiveAbilitiesForEntity(Lnet/minecraft/world/entity/LivingEntity;)Ljava/util/List;"),
            require = 0
    )
    private List<PassiveAbility> lotmcraftFixes$listDisabledToo(PassiveAbilityHandler handler, LivingEntity entity, Operation<List<PassiveAbility>> original) {
        return DisabledPassives.withBypass(() -> original.call(handler, entity));
    }

    /** Darken a switched-off passive and cross it out in red. */
    @WrapOperation(
            method = "renderPassiveSection",
            at = @At(value = "INVOKE", target = "Lde/jakob/lotm/gui/custom/introspect/IntrospectScreen;renderPassiveAbilityIcon(Lnet/minecraft/client/gui/GuiGraphics;Lde/jakob/lotm/beyonders/abilities/core/PassiveAbility;II)V"),
            require = 0
    )
    private void lotmcraftFixes$markDisabled(IntrospectScreen screen, GuiGraphics g, PassiveAbility passive, int x, int y, Operation<Void> original) {
        original.call(screen, g, passive, x, y);
        if (!DisabledPassives.isDisabledOnClient(passive.getId())) return;
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.fill(x, y, x + 16, y + 16, 0x88000000);
        for (int i = 1; i < 15; i++) {
            g.fill(x + i, y + i, x + i + 1, y + i + 2, 0xE0D43A3A);
            g.fill(x + 15 - i, y + i, x + 16 - i, y + i + 2, 0xE0D43A3A);
        }
        g.pose().popPose();
    }

    /** Add "Disabled" / "Click to disable" lines to the passive tooltip. */
    @WrapOperation(
            method = "renderPassiveTooltip",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;renderTooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;II)V"),
            require = 0
    )
    private void lotmcraftFixes$toggleHint(GuiGraphics g, Font font, List<Component> lines, Optional<TooltipComponent> image, int mx, int my, Operation<Void> original) {
        if (this.hoveredPassive != null && FixSettings.isOnClient(FixSettings.PASSIVE_SWITCHING)) {
            List<Component> withHint = new ArrayList<>(lines);
            if (!DisabledPassives.canToggle(this.hoveredPassive.getId())) {
                withHint.add(Component.translatable("passive.lotmcraft_fixes.tooltip.always_active").withStyle(ChatFormatting.DARK_GRAY));
            } else if (DisabledPassives.isDisabledOnClient(this.hoveredPassive.getId())) {
                withHint.add(Component.translatable("passive.lotmcraft_fixes.tooltip.disabled").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                withHint.add(Component.translatable("passive.lotmcraft_fixes.tooltip.click_enable").withStyle(ChatFormatting.GRAY));
            } else {
                withHint.add(Component.translatable("passive.lotmcraft_fixes.tooltip.click_disable").withStyle(ChatFormatting.DARK_GRAY));
            }
            lines = withHint;
        }
        original.call(g, font, lines, image, mx, my);
    }

    /** The grid asks "is slot i filled?" via size(); shift it by the scrolled rows. */
    @WrapOperation(
            method = "renderPassiveSection",
            at = @At(value = "INVOKE", target = "Ljava/util/List;size()I"),
            require = 0
    )
    private int lotmcraftFixes$scrolledSize(List<?> list, Operation<Integer> original) {
        int size = original.call(list);
        return list == this.passiveAbilities ? size - lotmcraftFixes$indexOffset() : size;
    }

    /** ...and fetches slot i via get(i); fetch the scrolled one instead. */
    @WrapOperation(
            method = "renderPassiveSection",
            at = @At(value = "INVOKE", target = "Ljava/util/List;get(I)Ljava/lang/Object;"),
            require = 0
    )
    private Object lotmcraftFixes$scrolledGet(List<?> list, int index, Operation<Object> original) {
        return original.call(list, list == this.passiveAbilities ? index + lotmcraftFixes$indexOffset() : index);
    }

    /** Draws "▲ 1/3 ▼" at the right of the heading when there are more than 18 passives. */
    @Inject(method = "renderPassiveSection", at = @At("TAIL"), require = 0)
    private void lotmcraftFixes$drawScrollIndicator(GuiGraphics g, int x, int y, int mouseX, int mouseY, CallbackInfo ci) {
        int max = lotmcraftFixes$maxOffset();
        if (max <= 0) return;
        int offset = lotmcraftFixes$indexOffset() / lotmcraftFixes$COLS;
        Font font = Minecraft.getInstance().font;

        int on = 0xFFE0D6C2;
        int off = 0xFF5A5248;
        String page = (offset + 1) + "/" + (max + 1);
        int right = x + 14 + 164 - 2;
        int top = y + 167;

        int downW = font.width("▼");
        int pageW = font.width(page);
        int upW = font.width("▲");
        int downX = right - downW;
        int pageX = downX - 3 - pageW;
        int upX = pageX - 3 - upW;

        g.drawString(font, "▲", upX, top, offset > 0 ? on : off, true);
        g.drawString(font, page, pageX, top, 0xFFB8AE9C, true);
        g.drawString(font, "▼", downX, top, offset < max ? on : off, true);
    }
}
