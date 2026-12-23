package com.green.lotmcraftfixes.client;

import com.green.lotmcraftfixes.settings.FixSettings;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PathwayInfos;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Everything LOTMCraft Fixes changes, as shown in the Beyonder (Introspect) menu.
 *
 * Each entry is either general (no pathways), shown under the Additions or Fixes tab, or tied to one
 * or more pathways, shown on that pathway's page under the Pathways tab. The Pathways list is built
 * from the entries, so registering an entry for a new pathway adds its button automatically.
 *
 * Entries with a switch id can be turned on and off per world (FixSettings); the rest are always on.
 */
public final class FixesPanel {
    private FixesPanel() {}

    public enum Category {
        ADDITION("Addition"), FIX("Fix"), CHANGE("Change");

        public final String label;

        Category(String label) {
            this.label = label;
        }
    }

    public record Entry(@Nullable String switchId, String name, String description, Category category, List<String> pathways) {
        public boolean toggleable() {
            return switchId != null;
        }

        public boolean general() {
            return pathways.isEmpty();
        }
    }

    private static final List<Entry> ENTRIES = new ArrayList<>();

    /** Adds an entry to the menu. Later features register theirs here. */
    public static void register(Entry entry) {
        ENTRIES.add(entry);
    }

    /** Removes entries, for example ones added by a demo. */
    public static void unregisterIf(Predicate<Entry> filter) {
        ENTRIES.removeIf(filter);
    }

    static {
        // ---- Additions (not tied to a pathway)
        register(new Entry(FixSettings.ARTIFACT_SHATTERING, "Artifact Shattering",
                "The Divine Manufacturer ritual shatters sealed artifacts into characteristics", Category.ADDITION, List.of()));
        register(new Entry(FixSettings.PASSIVE_SWITCHING, "Passive switching",
                "Players can switch their passives off in this menu", Category.ADDITION, List.of()));
        register(new Entry(null, "Passive scrolling",
                "The passive grid scrolls when you have more than 18 passives", Category.ADDITION, List.of()));
        register(new Entry(null, "Ally commands",
                "/ally chat, and ally requests that wait for offline players", Category.ADDITION, List.of()));
        register(new Entry(FixSettings.CONVERGENCE_TIMER, "Convergence Timer",
                "Players can use /convergence to check their remaining cooldown", Category.ADDITION, List.of()));

        // ---- Fixes (not tied to a pathway)
        register(new Entry(FixSettings.CHARACTERISTIC_DESPAWN, "Characteristic despawn",
                "Dropped characteristics despawn like normal items", Category.FIX, List.of()));
        register(new Entry(FixSettings.SPIRIT_VISION_NAMES, "Hidden names",
                "Spirit Vision scrambles the names of invisible players", Category.FIX, List.of()));
        register(new Entry(FixSettings.FOOL_CARD_DROPS, "No Fool card drops",
                "Stuck ability projectiles don't give Fool cards", Category.FIX, List.of()));
        register(new Entry(null, "Ingredient limit",
                "Ingredients used by lower-sequence recipes no longer vanish under the sequence limit", Category.FIX, List.of()));

        // ---- Pathway changes
        register(new Entry(FixSettings.PERMANENT_SEALS, "Permanent seals",
                "Door and Paragon seal characteristics permanently", Category.CHANGE, List.of("door", "paragon")));
        register(new Entry(FixSettings.PLANT_NURTURING, "Plant Nurturing",
                "Mother's Plant Nurturing ability is available", Category.ADDITION, List.of("mother")));
        register(new Entry(FixSettings.SPEAR_DISMOUNT, "Spear dismount",
                "Red Priests can get off the Flaming Spear", Category.FIX, List.of("red_priest")));
        register(new Entry(FixSettings.FIRE_RAVENS, "Seq 7 Fire Ravens",
                "Red Priest Sequence 7 summons a fire raven", Category.FIX, List.of("red_priest")));
        register(new Entry(FixSettings.FIRE_ARMOR_COST, "Fire Armor cost",
                "Each hit Fire Armor blocks costs 2% of your spirituality, as described, instead of half of it",
                Category.FIX, List.of("red_priest")));
        register(new Entry(FixSettings.PER_PLAYER_FIRE_ARMOR, "Fire Armor per player",
                "Each Red Priest has their own Fire Armor plates, so two wearers no longer break each other's armor",
                Category.FIX, List.of("red_priest")));
        register(new Entry(FixSettings.SOLAR_AURA_REGEN, "Sun aura Regeneration",
                "Solar Oath and Purification Halo's Regeneration actually heals (it never did)",
                Category.FIX, List.of("sun")));
        register(new Entry(FixSettings.SOLAR_AURA_ALLIES, "Sun auras spare allies",
                "Solar Oath, Purification Halo and Praise the Sun no longer purify your allies",
                Category.FIX, List.of("sun")));
        register(new Entry(FixSettings.LAST_CHANCE_THRESHOLDS, "Last Chance health",
                "Last Chance starts below 15% health and wears off at 50%, as described, instead of 10% and 30%",
                Category.FIX, List.of("black_emperor")));
        register(new Entry(FixSettings.LOCK_UNIQUENESS_SEFIROT, "Lock uniqueness and sefirot",
                "A player who dies keeps their Uniqueness and Sefirot, even if they regress out of the pathway",
                Category.ADDITION, List.of()));
        register(new Entry(FixSettings.LOST_CONTROL_REGRESSION, "Lost control regression",
                "Sequence 4 and stronger regress when they die from losing control, even with death regression off",
                Category.ADDITION, List.of()));
        register(new Entry(FixSettings.STACK_PROMPT, "Stacking confirmation",
                "Using a characteristic asks first, and shows what stacking it needs and does",
                Category.ADDITION, List.of()));
        register(new Entry(FixSettings.ACTING_PARAGON, "Acting methods",
                "27 acting methods for Paragon Sequences 9 to 1", Category.ADDITION, List.of("paragon")));
        register(new Entry(FixSettings.ACTING_HANGED_MAN, "Acting methods",
                "27 acting methods for Hanged Man Sequences 9 to 1", Category.ADDITION, List.of("hanged_man")));
    }

    /** General entries for the Additions tab (additions) or the Fixes tab (fixes and changes). */
    public static List<Entry> general(boolean additions) {
        return ENTRIES.stream()
                .filter(Entry::general)
                .filter(e -> additions == (e.category() == Category.ADDITION))
                .toList();
    }

    /** Every pathway with at least one entry, in name order. */
    public static List<String> pathways() {
        Set<String> ids = new LinkedHashSet<>();
        for (Entry e : ENTRIES) ids.addAll(e.pathways());
        return ids.stream().sorted(Comparator.comparing(FixesPanel::pathwayName)).toList();
    }

    public static List<Entry> forPathway(String pathway) {
        return ENTRIES.stream().filter(e -> e.pathways().contains(pathway)).toList();
    }

    public static String pathwayName(String pathway) {
        PathwayInfos info = BeyonderData.pathwayInfos.get(pathway);
        if (info != null) {
            String name = info.getName();
            if (name != null && !name.isBlank() && !name.startsWith("lotm.pathway.")) return name;
        }
        StringBuilder out = new StringBuilder();
        for (String word : pathway.split("_")) {
            if (word.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }

    /** The pathway's LOTMCraft colour, lightened if it's too dark to read on the menu's dark background. */
    public static int pathwayColor(String pathway) {
        PathwayInfos info = BeyonderData.pathwayInfos.get(pathway);
        if (info == null) return 0xFFE0D6C2;
        int r = (info.color() >> 16) & 0xFF, g = (info.color() >> 8) & 0xFF, b = info.color() & 0xFF;
        double luminance = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0;
        if (luminance < 0.5) {
            double mix = 0.5 - luminance;
            r = (int) (r + (255 - r) * mix);
            g = (int) (g + (255 - g) * mix);
            b = (int) (b + (255 - b) * mix);
        }
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    public static boolean isOn(Entry entry) {
        return !entry.toggleable() || FixSettings.isOnClient(entry.switchId());
    }

    public static void flip(Entry entry) {
        if (entry.toggleable()) FixSettings.requestSet(entry.switchId(), !isOn(entry));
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
