package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.ability.PlantNurturingAbility;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashSet;

@Mixin(value = AbilityHandler.class, remap = false)
public abstract class AbilityHandlerMixin {

    @Shadow @Final private HashSet<Ability> abilities;

    // The constructor builds its id lookup from `abilities` right after
    // registerAbilities() returns, so adding at the tail is early enough.
    @Inject(method = "registerAbilities", at = @At("TAIL"))
    private void lotmFixes$registerExtraAbilities(CallbackInfo ci) {
        this.abilities.add(new PlantNurturingAbility(PlantNurturingAbility.ID));
    }
}