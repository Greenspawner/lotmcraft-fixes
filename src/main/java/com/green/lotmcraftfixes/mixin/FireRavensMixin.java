package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.settings.FixSettings;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.red_priest.PyrokinesisAbility;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Pyrokinesis "Fire Ravens" spawns (7 - sequence) ravens, which is 0 at Sequence 7, the sequence that
 * unlocks the ability. Capping the sequence it sees at 6 gives Sequence 7 one raven and leaves every
 * other sequence's count unchanged.
 */
@Mixin(value = PyrokinesisAbility.class, remap = false)
public abstract class FireRavensMixin {

    @Redirect(
            method = "fireRavens",
            at = @At(value = "INVOKE",
                    target = "Lde/jakob/lotm/util/helper/AbilityUtil;getSeqWithArt(Lnet/minecraft/world/entity/LivingEntity;Lde/jakob/lotm/beyonders/abilities/core/Ability;)I"),
            remap = false)
    private int lotmFixes$atLeastOneRaven(LivingEntity entity, Ability ability) {
        int seq = AbilityUtil.getSeqWithArt(entity, ability);
        return FixSettings.isOn(FixSettings.FIRE_RAVENS) ? Math.min(seq, 6) : seq;
    }
}
