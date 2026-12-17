package com.green.lotmcraftfixes.client;

/**
 * Added to LOTMCraft's Introspect screen by IntrospectPassiveScrollMixin so the
 * passive ability grid (9 x 2 slots) can scroll when a player has more than 18 passives.
 */
public interface PassiveScrollAccess {
    /** Scrolls the passive grid by whole rows. Returns true if the scroll position changed. */
    boolean lotmcraftFixes$scrollPassives(int rows);

    /** True when the mouse is over the passive section of the screen. */
    boolean lotmcraftFixes$isOverPassives(double mouseX, double mouseY);

    /** Id of the passive in the grid slot under the mouse, or null. */
    String lotmcraftFixes$passiveIdAt(double mouseX, double mouseY);
}
