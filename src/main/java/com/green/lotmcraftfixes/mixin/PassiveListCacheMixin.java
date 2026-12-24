package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.passives.DisabledPassives;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * LOTMCraft reuses its list of a player's passives for up to a second. The Introspect screen's list also
 * holds switched-off passives, so the two must not share that copy: icons vanished and the grid shifted,
 * and switched-off passives briefly counted as on.
 */
@Mixin(value = PassiveAbilityHandler.class, remap = false)
public abstract class PassiveListCacheMixin {
    @WrapOperation(method = "getPassiveAbilitiesForEntity", at = @At(value = "INVOKE", target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"), require = 0)
    private Object lotmcraftFixes$skipSharedCopy(Map<?, ?> cache, Object key, Operation<Object> original) {
        return DisabledPassives.isBypassing() ? null : original.call(cache, key);
    }

    @WrapOperation(method = "getPassiveAbilitiesForEntity", at = @At(value = "INVOKE", target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"), require = 0)
    private Object lotmcraftFixes$keepOutOfSharedCopy(Map<?, ?> cache, Object key, Object value, Operation<Object> original) {
        return DisabledPassives.isBypassing() ? null : original.call(cache, key, value);
    }

    /** The screen's list: the same order every time (weakest sequence first, then by id), each id once. */
    @WrapOperation(method = "getPassiveAbilitiesForEntity", at = @At(value = "INVOKE", target = "Ljava/util/stream/Stream;toList()Ljava/util/List;"), require = 0)
    private List<PassiveAbility> lotmcraftFixes$steadyOrder(Stream<PassiveAbility> passives, Operation<List<PassiveAbility>> original, LivingEntity entity) {
        if (!DisabledPassives.isBypassing()) return original.call(passives);
        String pathway = BeyonderData.getPathway(entity);
        Set<String> seen = new HashSet<>();
        return original.call(passives
                .sorted(Comparator.<PassiveAbility>comparingInt(p -> -p.getRequirements().getOrDefault(pathway, -1)).thenComparing(PassiveAbility::getId))
                .filter(p -> seen.add(p.getId())));
    }
}
