package com.green.lotmcraftfixes.mixin;

import com.green.lotmcraftfixes.acting.FixesActingTasks;
import com.green.lotmcraftfixes.settings.FixSettings;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.jakob.lotm.beyonders.acting.ActingTask;
import de.jakob.lotm.beyonders.acting.ActingTaskRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** Hides this mod's acting methods for a pathway while its "Acting methods" switch is off in this world. */
@Mixin(value = ActingTaskRegistry.class, remap = false)
public abstract class ActingTaskRegistryMixin {
    @ModifyReturnValue(method = "getTasksFor", at = @At("RETURN"), require = 0)
    private static List<ActingTask> lotmcraftFixes$hideSwitchedOff(List<ActingTask> tasks) {
        boolean anyOff = false;
        for (ActingTask task : tasks) {
            if (task instanceof FixesActingTasks.Task t && !FixSettings.isOn(t.switchId)) {
                anyOff = true;
                break;
            }
        }
        if (!anyOff) return tasks;
        return tasks.stream().filter(t -> !(t instanceof FixesActingTasks.Task f) || FixSettings.isOn(f.switchId)).toList();
    }
}
