package com.green.lotmcraftfixes.ritual;

import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Remembers offerings a ritual has already used. Ritualistic Magic Master can repeat a finished ritual with the
 * same offerings, which must not give items a second time.
 */
final class HandledOfferings {
    /** Item stacks compare by identity, so only the very same offering counts as equal. */
    private static final Map<List<ItemStack>, Boolean> HANDLED = new WeakHashMap<>();

    private HandledOfferings() {
    }

    /**
     * True the first time these offerings are seen. Rituals without offerings (recited with Nature Interaction)
     * always count as new, because every empty list is equal.
     */
    static boolean claim(List<ItemStack> sacrifices) {
        return sacrifices.isEmpty() || HANDLED.put(sacrifices, Boolean.TRUE) == null;
    }
}
