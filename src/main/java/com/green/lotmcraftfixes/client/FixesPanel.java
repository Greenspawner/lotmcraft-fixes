package com.green.lotmcraftfixes.client;

import com.green.lotmcraftfixes.settings.FixSettings;
import net.minecraft.client.Minecraft;

import java.util.List;

/**
 * The LOTMCraft Fixes switches shown in the Beyonder (Introspect) menu. The values live in
 * FixSettings (saved with the world); flipping one asks the server to change it.
 */
public final class FixesPanel {
    private FixesPanel() {}

    public record Fix(String id, String name, String description) {}

    public static final List<Fix> FIXES = List.of(
            new Fix(FixSettings.SPEAR_DISMOUNT, "Spear dismount", "Red Priests can get off the Flaming Spear"),
            new Fix(FixSettings.PLANT_NURTURING, "Plant Nurturing", "Mother's Plant Nurturing ability is available"),
            new Fix(FixSettings.PERMANENT_SEALS, "Permanent seals", "Door and Paragon seal characteristics permanently"),
            new Fix(FixSettings.FIRE_RAVENS, "Seq 7 Fire Ravens", "Red Priest Sequence 7 summons a fire raven"),
            new Fix(FixSettings.ARTIFACT_SHATTERING, "Artifact Shattering", "The Divine Manufacturer ritual can shatter artifacts"),
            new Fix(FixSettings.CHARACTERISTIC_DESPAWN, "Characteristic despawn", "Dropped characteristics despawn like normal items"),
            new Fix(FixSettings.SPIRIT_VISION_NAMES, "Hidden names", "Spirit Vision scrambles the names of invisible players"),
            new Fix(FixSettings.FOOL_CARD_DROPS, "No Fool card drops", "Stuck ability projectiles don't give Fool cards"),
            new Fix(FixSettings.PASSIVE_SWITCHING, "Passive switching", "Players can switch their passives off in this menu"));

    public static boolean isOn(String id) {
        return FixSettings.isOnClient(id);
    }

    public static void flip(String id) {
        FixSettings.requestSet(id, !isOn(id));
    }

    /**
     * Who may see the panel: anyone in singleplayer (including the host of a LAN world),
     * otherwise only operators (permission level 2, the level needed for /gamerule).
     * The server checks this again (FixSettings.canChange) before changing anything.
     */
    public static boolean canSee() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        return mc.hasSingleplayerServer() || mc.player.hasPermissions(2);
    }
}
