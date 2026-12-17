package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.passives.DisabledPassives;
import de.jakob.lotm.beyonders.abilities.abyss.passives.UnshackledDesireAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.justiciar.passives.ChaosHuntingAbility;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A passive the player switched off never "applies" to them, so it stops ticking and stops
 * reacting to events. Chaos Hunting and Unshackled Desire override shouldApplyTo, so they are
 * hooked as well.
 */
@Mixin(value = {PassiveAbility.class, ChaosHuntingAbility.class, UnshackledDesireAbility.class}, remap = false)
public abstract class PassiveDisableMixin {

    @Inject(method = "shouldApplyTo", at = @At("HEAD"), cancellable = true, require = 0)
    private void lotmcraftFixes$skipDisabled(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (DisabledPassives.isBypassing()) return;
        if (DisabledPassives.isDisabled(entity, ((PassiveAbility) (Object) this).getId())) {
            cir.setReturnValue(false);
        }
    }
}
