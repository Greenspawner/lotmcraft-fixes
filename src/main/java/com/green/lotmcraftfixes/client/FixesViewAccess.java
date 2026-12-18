package com.green.lotmcraftfixes.client;

/** Implemented by the Introspect screen (through a mixin) so the client event handlers can reach the Fixes page. */
public interface FixesViewAccess {
    boolean lotmcraftFixes$isFixesOpen();

    /** Scrolls the Fixes page's list by one row if the mouse is over it; returns true if it was. */
    boolean lotmcraftFixes$scrollFixes(double mouseX, double mouseY, int direction);
}
