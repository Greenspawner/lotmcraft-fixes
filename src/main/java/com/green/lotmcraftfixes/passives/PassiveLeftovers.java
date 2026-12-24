package com.green.lotmcraftfixes.passives;

import com.mojang.logging.LogUtils;
import de.jakob.lotm.beyonders.abilities.black_emperor.passives.EndlessDefinitionAbility;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.common.SpiritVisionAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.lang.reflect.Field;
import java.util.Collection;
import java.util.Iterator;
import java.util.Map;

/**
 * A few LOTMCraft passives only undo their effect while they keep ticking, so switching one off at the
 * wrong moment left the effect behind. This removes it.
 */
final class PassiveLeftovers {
    private PassiveLeftovers() {}

    static void clear(ServerPlayer player, PassiveAbility passive) {
        switch (passive.getId()) {
            // Added again every tick in water, and removeModifier only takes one off
            case "riptide_ability" -> player.getData(ModAttachments.MULTIPLIER_MODIFIER_COMPONENT).modifiers.remove("riptide");
            case "malice_sense_ability", "mirror_sight_ability" -> clearGlow(player, passive, "GLOWING");
            case "high_spirituality_darkness_ability" -> clearGlow(player, passive, "HIGHLIGHTED");
            case "endless_definition_ability" -> disarmRedefinitions(player);
            default -> {}
        }
    }

    /** Enemies already marked would still have their next ability redefined. */
    private static void disarmRedefinitions(ServerPlayer player) {
        try {
            Field field = EndlessDefinitionAbility.class.getDeclaredField("ROLLS");
            field.setAccessible(true);
            Iterator<?> rolls = ((Map<?, ?>) field.get(null)).values().iterator();
            while (rolls.hasNext()) {
                Object roll = rolls.next();
                Field owner = roll.getClass().getDeclaredField("owner");
                owner.setAccessible(true);
                if (player.getUUID().equals(owner.get(roll))) rolls.remove();
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            LogUtils.getLogger().warn("Could not disarm Endless Definition", e);
        }
    }

    /** The passive remembers who it made glow for this player, as entities or entity ids. */
    private static void clearGlow(ServerPlayer player, PassiveAbility passive, String fieldName) {
        try {
            Field field = passive.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            if (!(((Map<?, ?>) field.get(null)).remove(player.getUUID()) instanceof Collection<?> glowing)) return;
            for (Object o : glowing) {
                Entity entity = o instanceof Entity e ? e : o instanceof Integer id ? player.serverLevel().getEntity(id) : null;
                if (entity != null) SpiritVisionAbility.setGlowingForPlayer(entity, player, false);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            LogUtils.getLogger().warn("Could not clear the glow left by {}", passive.getId(), e);
        }
    }
}
