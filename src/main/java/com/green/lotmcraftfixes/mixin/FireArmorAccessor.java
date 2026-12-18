package com.green.lotmcraftfixes.mixin;

import de.jakob.lotm.beyonders.abilities.red_priest.FireArmorAbility;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = FireArmorAbility.class, remap = false)
public interface FireArmorAccessor {
    @Invoker("spawnFlameCloak")
    static void lotmcraftFixes$spawnFlameCloak(ServerLevel level, Player player) {
        throw new AssertionError();
    }
}
