package com.green.lotmcraftfixes.limit;

import de.jakob.lotm.beyonders.potions.PotionRecipe;
import de.jakob.lotm.beyonders.potions.PotionRecipes;
import de.jakob.lotm.item.PotionIngredient;
import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * LOTMCraft deletes a potion ingredient from opened inventories when the ingredient's own pathway and
 * sequence are "full" under the amountOfSeq gamerules. That goes wrong when an ingredient is tagged with a
 * stronger sequence than a recipe that needs it (Real Ancient Historical Records is tagged Sequence 3 but
 * Archeologist, Paragon 8, needs it), and when its pathways are stored as one combined name like
 * "fool,mother", which no player ever has.
 *
 * The fix: an ingredient is only deleted when every potion recipe that uses it is full for that potion's
 * own pathway and sequence. Ingredients that no recipe uses keep LOTMCraft's rule, with the combined
 * pathway names split up.
 */
public final class RecipeAwareLimit {
    /** Returned in place of an ingredient's pathways to make LOTMCraft's check delete it. */
    public static final String DENY = "\u0000lotmcraft_fixes:deny";
    private static final String[] KEEP = new String[0];

    private record Use(String pathway, int sequence) {
    }

    private static Map<Item, List<Use>> uses = Map.of();
    private static int builtFrom = -1;

    private RecipeAwareLimit() {
    }

    /** Replaces getPathways() in LOTMCraft's deletion loop: no pathways keeps the item, DENY deletes it. */
    public static String[] pathwaysForLimit(PotionIngredient ingredient, String[] original) {
        return isAllowed(ingredient, original) ? KEEP : new String[]{DENY};
    }

    public static boolean isAllowed(PotionIngredient ingredient, String[] original) {
        List<Use> recipes = usesOf(ingredient);
        if (!recipes.isEmpty()) {
            for (Use use : recipes) {
                if (BeyonderData.playerMap.check(use.pathway(), use.sequence())) return true;
            }
            return false;
        }
        for (String pathway : splitPathways(original)) {
            if (!BeyonderData.playerMap.check(pathway, ingredient.getSequence())) return false;
        }
        return true;
    }

    /** "fool,mother" -> fool, mother. "wheel" is LOTMCraft's id "wheel_of_fortune". */
    public static List<String> splitPathways(String[] original) {
        List<String> out = new ArrayList<>();
        if (original == null) return out;
        for (String entry : original) {
            if (entry == null) continue;
            for (String part : entry.split(",")) {
                String p = part.trim();
                if (p.isEmpty()) continue;
                if (p.equals("wheel")) p = "wheel_of_fortune";
                if (!out.contains(p)) out.add(p);
            }
        }
        return out;
    }

    private static List<Use> usesOf(Item item) {
        if (!PotionRecipes.initialized) PotionRecipes.initPotionRecipes();
        if (builtFrom != PotionRecipes.RECIPES.size()) rebuild();
        return uses.getOrDefault(item, List.of());
    }

    private static synchronized void rebuild() {
        Map<Item, List<Use>> map = new HashMap<>();
        for (PotionRecipe recipe : PotionRecipes.RECIPES) {
            if (recipe == null || recipe.potion() == null) continue;
            Use use = new Use(recipe.potion().getPathway(), recipe.potion().getSequence());
            List<ItemStack> stacks = new ArrayList<>(recipe.supplementaryIngredients());
            stacks.add(recipe.mainIngredient());
            for (ItemStack stack : stacks) {
                if (stack == null || stack.isEmpty()) continue;
                List<Use> list = map.computeIfAbsent(stack.getItem(), k -> new ArrayList<>());
                if (!list.contains(use)) list.add(use);
            }
        }
        uses = map;
        builtFrom = PotionRecipes.RECIPES.size();
    }
}
