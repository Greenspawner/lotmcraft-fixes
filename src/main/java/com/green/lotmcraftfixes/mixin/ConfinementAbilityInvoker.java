package com.green.lotmcraftfixes.mixin;

import de.jakob.lotm.beyonders.abilities.justiciar.ConfinementAbility;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** LOTMCraft's own way to end a Confinement, which also takes its barrier blocks away. */
@Mixin(value = ConfinementAbility.class, remap = false)
public interface ConfinementAbilityInvoker {
    @Invoker("removeZone")
    static void lotmcraftFixes$removeZone(ConfinementAbility.ConfinementZone zone, ServerLevel level) {
        throw new AssertionError();
    }
}
