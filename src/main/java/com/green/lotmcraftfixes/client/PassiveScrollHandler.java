package com.green.lotmcraftfixes.client;

import com.green.lotmcraftfixes.LotmcraftFixes;
import com.green.lotmcraftfixes.passives.DisabledPassives;
import com.green.lotmcraftfixes.settings.FixSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Mouse input for the Introspect screen's passive grid:
 * the wheel scrolls it, and left-clicking a passive switches it off or back on.
 */
@EventBusSubscriber(modid = LotmcraftFixes.MODID, value = Dist.CLIENT)
public final class PassiveScrollHandler {
    private PassiveScrollHandler() {}

    @SubscribeEvent
    public static void onScroll(ScreenEvent.MouseScrolled.Pre event) {
        if (event.getScreen() instanceof FixesViewAccess v && v.lotmcraftFixes$isFixesOpen()) {
            // The Fixes page's list scrolls instead of the (hidden) passive grid
            double d = event.getScrollDeltaY();
            if (d != 0 && v.lotmcraftFixes$scrollFixes(event.getMouseX(), event.getMouseY(), d > 0 ? -1 : 1)) event.setCanceled(true);
            return;
        }
        if (!(event.getScreen() instanceof PassiveScrollAccess grid)) return;
        if (!grid.lotmcraftFixes$isOverPassives(event.getMouseX(), event.getMouseY())) return;
        double delta = event.getScrollDeltaY();
        if (delta == 0) return;
        if (grid.lotmcraftFixes$scrollPassives(delta > 0 ? -1 : 1)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onClick(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getButton() != 0) return;
        if (!(event.getScreen() instanceof PassiveScrollAccess grid)) return;
        if (event.getScreen() instanceof FixesViewAccess v && v.lotmcraftFixes$isFixesOpen()) return;
        String id = grid.lotmcraftFixes$passiveIdAt(event.getMouseX(), event.getMouseY());
        if (id == null || !DisabledPassives.canToggle(id) || !FixSettings.isOnClient(FixSettings.PASSIVE_SWITCHING)) return;
        DisabledPassives.requestToggle(Minecraft.getInstance().player, id);
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        event.setCanceled(true);
    }
}
