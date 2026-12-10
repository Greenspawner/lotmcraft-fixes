package com.green.lotmcraftfixes.client;

/**
 * Lets a Principles Authority "Increase Gravity" visual (Paragon VFX kind 14) be drawn smaller.
 *
 * The server marks a scaled copy by sending ParagonVfxPacket kind 14 with mode = scale in percent
 * (LotMCraft itself always sends mode 0 for this kind). VfxManagerMixin reads that while the effect is
 * being created and IngravVfxMixin keeps it on the effect and shrinks its drawing.
 */
public final class ScaledGravityVfx {
    public static final int KIND_INCREASE_GRAVITY = 14;

    /** Scale for the Ingrav effect currently being constructed; 1 means the normal size. */
    public static float pendingScale = 1.0F;

    private ScaledGravityVfx() {
    }
}
