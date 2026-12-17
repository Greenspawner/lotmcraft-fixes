package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.settings.FixSettings;
import de.jakob.lotm.rendering.SpiritVisionOverlayRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.Random;

@Mixin(value = SpiritVisionOverlayRenderer.class, remap = false)
public class SpiritVisionOverlayMixin {

    @ModifyVariable(
            method = "renderOverlay",
            at = @At(
                    value = "INVOKE",
                    target = "Lde/jakob/lotm/beyonders/abilities/visionary/handlers/VisionaryHandler;shouldStayInvisible"
            ),
            ordinal = 0,
            remap = false
    )
    private static String lotmcraftFixes$obfuscateInvisibleName(String name) {
        if (!FixSettings.isOn(FixSettings.SPIRIT_VISION_NAMES)) return name;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return name;

        LivingEntity target = SpiritVisionOverlayRenderer.entitiesLookedAt.get(mc.player.getUUID());
        if (!(target instanceof Player) || !target.isInvisible()) return name;

        // Length is stable per player and re-rolled about every 2 seconds
        long bucket = mc.level.getGameTime() / 40L;
        Random rng = new Random(target.getUUID().hashCode() * 31L + bucket);
        int length = 4 + rng.nextInt(9); // 4 to 12 characters

        return "§k" + "a".repeat(length);
    }
}