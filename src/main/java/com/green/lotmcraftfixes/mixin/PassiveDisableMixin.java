package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.passives.DisabledPassives;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import de.jakob.lotm.beyonders.abilities.abyss.passives.UnshackledDesireAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.justiciar.passives.ChaosHuntingAbility;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

/**
 * A passive the player switched off never "applies" to them, so it stops ticking and stops
 * reacting to events. Chaos Hunting and Unshackled Desire override shouldApplyTo, so they are
 * hooked as well.
 *
 * This wraps the whole method, including what other addons add to it: Great Old Ones, boons and
 * borrowed passives answer "yes" there, which used to win over the player's choice.
 */
@Mixin(value = {PassiveAbility.class, ChaosHuntingAbility.class, UnshackledDesireAbility.class}, priority = 2000, remap = false)
public abstract class PassiveDisableMixin {

    @WrapMethod(method = "shouldApplyTo", require = 0)
    private boolean lotmcraftFixes$skipDisabled(LivingEntity entity, Operation<Boolean> original) {
        if (!DisabledPassives.isBypassing() && DisabledPassives.isDisabled(entity, ((PassiveAbility) (Object) this).getId())) return false;
        return original.call(entity);
    }
}
