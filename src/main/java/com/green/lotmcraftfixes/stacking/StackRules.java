package com.green.lotmcraftfixes.stacking;

import de.jakob.lotm.beyonders.corruption.characteristic.PathwayConflicts;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;

/** Works out, without side effects, what LOTMCraft will do when a player takes in a characteristic. */
final class StackRules {
    private StackRules() {}

    /** Mirrors BeyonderCharacteristicItem.use and PathwayConflicts.onCharacteristic (which kills the player when it answers FATAL). */
    static StackPrompt.Kind kind(ServerPlayer player, String pathway, int sequence) {
        if (PathwayConflicts.matchesHistory(player, pathway, sequence)) return StackPrompt.Kind.STACK;
        if (pathway.equals(BeyonderData.getPathway(player))) return StackPrompt.Kind.CORRUPTING;

        String own = BeyonderData.getPathway(player, true);
        String nonAdjacent = CorruptionManager.get(player).getNonAdjPathway();
        if (!nonAdjacent.isEmpty() && pathway.equals(nonAdjacent)) return StackPrompt.Kind.FOREIGN;
        boolean adjacent = PathwayConflicts.adjacent(own, pathway);
        if (nonAdjacent.isEmpty() || adjacent && !PathwayConflicts.adjacent(nonAdjacent, pathway)) {
            if (adjacent) return StackPrompt.Kind.CORRUPTING;
            return BeyonderData.getSequence(player, false, true) > 2 ? StackPrompt.Kind.FATAL : StackPrompt.Kind.FOREIGN;
        }
        return StackPrompt.Kind.FATAL;
    }
}
