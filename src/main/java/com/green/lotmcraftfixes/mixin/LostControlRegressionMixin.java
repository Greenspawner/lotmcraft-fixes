package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.settings.FixSettings;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.events.BeyonderEventHandler;
import de.jakob.lotm.gamerule.ModGameRules;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.GameRules;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lost control regression: with regressSequenceOnDeath off, a Sequence 4 or stronger Beyonder who dies from
 * losing control still regresses, exactly as if the gamerule were on (one sequence down, characteristic dropped,
 * LOTMCraft's regression invulnerability and Mythical Creature rules unchanged).
 *
 * A death counts as losing control when the killing damage is LOTMCraft's "lost control" damage type (low sanity,
 * corruption, and abilities that make a target lose control), or when the player dies at below 5 sanity, where
 * LOTMCraft puts them in its Losing Control state.
 *
 * LOTMCraft regresses in two steps that both check the gamerule: BeyonderEventHandler.onDeath lowers the stored
 * sequence, then onPlayerDrops applies it and drops the characteristic. The decision is made once, at death, and
 * remembered for the drops step.
 */
@Mixin(value = BeyonderEventHandler.class, remap = false)
public abstract class LostControlRegressionMixin {
    @Unique private static final int WEAKEST_SEQUENCE = 4;
    @Unique private static final float LOSING_CONTROL_SANITY = 0.05F;
    @Unique private static final Set<UUID> lotmcraftFixes$regressing = ConcurrentHashMap.newKeySet();

    @Unique
    private static boolean lotmcraftFixes$lostControl(ServerPlayer player, DamageSource source) {
        if (!FixSettings.isOn(FixSettings.LOST_CONTROL_REGRESSION)) return false;
        if (!BeyonderData.isBeyonder(player) || BeyonderData.getSequence(player) > WEAKEST_SEQUENCE) return false;
        if (source != null && source.is(ModDamageTypes.LOOSING_CONTROL)) return true;
        return player.getData(ModAttachments.SANITY_COMPONENT).getSanity() < LOSING_CONTROL_SANITY;
    }

    @WrapOperation(method = "onDeath", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"),
            require = 0)
    private static boolean lotmcraftFixes$regressOnDeath(GameRules rules, GameRules.Key<GameRules.BooleanValue> key,
                                                         Operation<Boolean> original, @Local(argsOnly = true) LivingDeathEvent event) {
        boolean on = original.call(rules, key);
        if (on || key != ModGameRules.REGRESS_SEQUENCE_ON_DEATH || !(event.getEntity() instanceof ServerPlayer player)) return on;
        if (!lotmcraftFixes$lostControl(player, event.getSource())) return false;
        lotmcraftFixes$regressing.add(player.getUUID());
        return true;
    }

    @WrapOperation(method = "onPlayerDrops", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"),
            require = 0)
    private static boolean lotmcraftFixes$regressOnDrops(GameRules rules, GameRules.Key<GameRules.BooleanValue> key,
                                                         Operation<Boolean> original, @Local(argsOnly = true) LivingDropsEvent event) {
        boolean on = original.call(rules, key);
        if (on || key != ModGameRules.REGRESS_SEQUENCE_ON_DEATH) return on;
        return lotmcraftFixes$regressing.remove(event.getEntity().getUUID());
    }
}
