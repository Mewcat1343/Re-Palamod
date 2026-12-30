package net.mew.repalamod.grinder;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class GrinderRecipes {
    public record Recipe(int cost, String paladium, String green) {}

    private static final Map<String, Recipe> BY_PATTERN = new LinkedHashMap<>();

    static {
        add("block_pattern", 9, "paladium_block", "green_paladium_block");
        add("ingot_pattern", 1, "paladium_ingot", "green_paladium_ingot");
        head("shovel_pattern", 1, "shovel");
        head("fastsword_pattern", 1, "fastsword");
        head("sword_pattern", 2, "sword");
        head("radius_hoe_pattern", 2, "hoe");
        head("broadsword_pattern", 4, "broadsword");
        head("hammer_pattern", 4, "hammer");
        head("excavator_pattern", 4, "excavator");
        head("axe_pattern", 3, "axe");
        head("pickaxe_pattern", 3, "pickaxe");
    }

    private GrinderRecipes() {}

    private static void add(String pattern, int cost, String paladium, String green) {
        BY_PATTERN.put(pattern, new Recipe(cost, paladium, green));
    }

    private static void head(String pattern, int cost, String tool) {
        add(pattern, cost, "paladium_" + tool + "_head", "green_paladium_" + tool + "_head");
    }

    private static String path(ItemStack stack) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key != null && "repalamod".equals(key.getNamespace()) ? key.getPath() : "";
    }

    public static Recipe forPattern(ItemStack stack) {
        return BY_PATTERN.get(path(stack));
    }

    public static Map<String, Recipe> all() {
        return Collections.unmodifiableMap(BY_PATTERN);
    }

    public static ItemStack result(Recipe recipe, boolean green) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("repalamod", green ? recipe.green() : recipe.paladium()));
        return item == null || item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    public static boolean isHead(ItemStack stack) {
        return path(stack).endsWith("_head");
    }

    public static boolean isStick(ItemStack stack) {
        return path(stack).equals("iron_stick");
    }

    public static ItemStack assemble(ItemStack head, ItemStack stick) {
        if (!isHead(head) || !isStick(stick)) return ItemStack.EMPTY;
        String headPath = path(head);
        // The hoe heads are named "*_hoe_head" but assemble into "*_radius_hoe".
        String toolPath = headPath.substring(0, headPath.length() - "_head".length()).replace("_hoe", "_radius_hoe");
        Item tool = ForgeRegistries.ITEMS.getValue(new ResourceLocation("repalamod", toolPath));
        return tool == null || tool == Items.AIR ? ItemStack.EMPTY : new ItemStack(tool);
    }
}