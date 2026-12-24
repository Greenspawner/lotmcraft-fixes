package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.passives.DisabledPassives;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import de.jakob.lotm.beyonders.abilities.abyss.passives.DevilBloodlines.DevilBloodlineAbilites.FlameDevil.BloodlineFilthFlameSpiritAbility;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

/** Filth Flame Spirit only checked the bloodline and sequence. */
@Mixin(value = BloodlineFilthFlameSpiritAbility.class, priority = 2000, remap = false)
public abstract class FilthFlameDisableMixin {
    @WrapMethod(method = "isFilthFlameSpirit", require = 0)
    private static boolean lotmcraftFixes$notIfDisabled(LivingEntity entity, Operation<Boolean> original) {
        return !DisabledPassives.isDisabled(entity, "bloodline_filth_flame_spirit_ability") && original.call(entity);
    }
}
