package com.green.lotmcraftfixes;

import com.green.lotmcraftfixes.mixin.BalancingZoneAccessor;
import com.green.lotmcraftfixes.mixin.ConfinementAbilityInvoker;
import de.jakob.lotm.attachments.DisabledAbilitiesComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.MultiplierModifierComponent;
import de.jakob.lotm.beyonders.abilities.justiciar.BalancingAbility;
import de.jakob.lotm.beyonders.abilities.justiciar.ConfinementAbility;
import de.jakob.lotm.beyonders.abilities.justiciar.JurisdictionAbility;
import de.jakob.lotm.beyonders.abilities.justiciar.OrderProxyAbility;
import de.jakob.lotm.beyonders.abilities.justiciar.ProhibitionAbility;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.List;
import java.util.Set;

/**
 * /clearjurisdictions: ends every area a Justiciar has placed on the server, and removes what those areas and
 * laws left on players and mobs.
 *
 * LOTMCraft saves the power changes and seals of Justiciar laws with the player, but not the timers that end
 * them, so someone who logs out or is unloaded in the meantime can keep them for good.
 */
@EventBusSubscriber(modid = LotmcraftFixes.MODID)
public final class ClearJurisdictionsCommand {
    private static final Set<String> LAW_MODIFIERS = Set.of("law_weaken", "law_enhance", "punishment_buff", "punishment_debuff");
    private static final String BALANCING_MODIFIER = "balancing_zone_";
    private static final String SACRIFICE_MODIFIER = "order_sacrifice_boost";
    private static final String SEAL_CAUSE = "law_of_sealing";

    /** How many areas were ended, and how many players and mobs had something removed. */
    public record Result(int areas, int entities) {}

    private ClearJurisdictionsCommand() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("clearjurisdictions")
                .requires(source -> source.hasPermission(2))
                .executes(ctx -> {
                    Result result = clear(ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> Component.literal("Cleared " + result.areas() + " Justiciar area(s), and lingering effects from "
                            + result.entities() + " player(s) and mob(s)."), true);
                    return result.areas() + result.entities();
                }));
    }

    public static Result clear(MinecraftServer server) {
        int areas = clearAreas();
        OrderProxyAbility.NO_REVIVAL_ENTITIES.clear(); // these could not heal for a while

        int entities = 0;
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof LivingEntity living && clearEntity(living)) entities++;
            }
        }
        return new Result(areas, entities);
    }

    private static int clearAreas() {
        int count = 0;
        for (JurisdictionAbility.JurisdictionZone zone : JurisdictionAbility.ACTIVE_ZONES) {
            zone.deactivate();
            FxHandler.cancelOnEntity(zone.level, zone.auraEffect);
            count++;
        }
        JurisdictionAbility.ACTIVE_ZONES.clear();

        for (ConfinementAbility.ConfinementZone zone : ConfinementAbility.ACTIVE_ZONES) {
            ConfinementAbilityInvoker.lotmcraftFixes$removeZone(zone, zone.level);
            count++;
        }
        for (BalancingAbility.BalancingZone zone : BalancingAbility.ACTIVE_ZONES) {
            ((BalancingZoneAccessor) zone).lotmcraftFixes$setExpiryTick(0);
            count++;
        }
        BalancingAbility.ACTIVE_ZONES.clear();

        for (List<?> zones : List.of(ProhibitionAbility.ACTIVE_ZONES, OrderProxyAbility.PERMANENT_PROHIBITION_ZONES,
                OrderProxyAbility.PERMANENT_LAW_ZONES)) {
            count += zones.size();
            zones.clear();
        }
        return count;
    }

    private static boolean clearEntity(LivingEntity entity) {
        boolean changed = false;
        if (entity.hasData(ModAttachments.MULTIPLIER_MODIFIER_COMPONENT)) {
            MultiplierModifierComponent power = entity.getData(ModAttachments.MULTIPLIER_MODIFIER_COMPONENT);
            // An Order Sacrifice that is still going on ends by itself
            boolean sacrificing = OrderProxyAbility.IMMUNE_ENTITIES.contains(entity.getUUID());
            changed = power.modifiers.keySet().removeIf(cause -> LAW_MODIFIERS.contains(cause) || cause.startsWith(BALANCING_MODIFIER)
                    || cause.equals(SACRIFICE_MODIFIER) && !sacrificing);
        }
        if (entity.hasData(ModAttachments.DISABLED_ABILITIES_COMPONENT)) {
            DisabledAbilitiesComponent seals = entity.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT);
            int before = seals.getAllDisabledAbilities().size();
            for (DisabledAbilitiesComponent.DisabledAbility sealed : seals.getAllDisabledAbilities()) {
                seals.enableSpecificAbility(sealed.ability(), SEAL_CAUSE);
            }
            changed |= seals.getAllDisabledAbilities().size() != before;
        }
        // The flying prohibition takes flight away from creative players until they change game mode
        if (entity instanceof ServerPlayer player && player.isCreative() && !player.getAbilities().mayfly) {
            player.getAbilities().mayfly = true;
            player.onUpdateAbilities();
            changed = true;
        }
        return changed;
    }
}
