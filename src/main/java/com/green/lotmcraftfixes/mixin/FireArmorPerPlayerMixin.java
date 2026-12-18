package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.firearmor.PerPlayerFireArmor;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.red_priest.FireArmorAbility;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Routes Fire Armor to PerPlayerFireArmor, so each wearer has their own plates (see that class). */
@Mixin(value = FireArmorAbility.class, remap = false)
public abstract class FireArmorPerPlayerMixin extends ToggleAbility {
    protected FireArmorPerPlayerMixin(String id) {
        super(id);
    }

    @Inject(method = "start", at = @At("HEAD"), cancellable = true, require = 0)
    private void lotmcraftFixes$start(Level level, LivingEntity entity, CallbackInfo ci) {
        if (level.isClientSide || !PerPlayerFireArmor.shouldStart()) return;
        PerPlayerFireArmor.start(level, entity);
        ci.cancel();
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 0)
    private void lotmcraftFixes$tick(Level level, LivingEntity entity, CallbackInfo ci) {
        if (level.isClientSide || !PerPlayerFireArmor.has(entity)) return;
        ci.cancel();
        if (!PerPlayerFireArmor.tick(entity)) {
            this.cancel((ServerLevel) level, entity);
        } else if (entity instanceof Player player) {
            FireArmorAccessor.lotmcraftFixes$spawnFlameCloak((ServerLevel) level, player);
        }
    }

    @Inject(method = "stop", at = @At("HEAD"), cancellable = true, require = 0)
    private void lotmcraftFixes$stop(Level level, LivingEntity entity, CallbackInfo ci) {
        if (level.isClientSide || !PerPlayerFireArmor.has(entity)) return;
        PerPlayerFireArmor.stop(level, entity);
        ci.cancel();
    }
}
