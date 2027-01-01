package net.mew.repalamod.content.job;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What each step of a job gives and allows. Miner, farmer and hunter follow the tables of the Bedrock server for the
 * items this mod has. That server has no alchemist yet: its table is a choice of this mod.
 */
public final class JobTable {
    /** An item asks for a step of a job before anybody can craft, use, wear or place it. */
    public record Lock(Job job, int step) {
        public int level() {
            return Job.levelOfStep(step);
        }
    }

    private static final int[] MONEY = {1000, 3000, 5000, 10_000, 15_000, 20_000, 25_000, 30_000, 35_000, 40_000, 45_000, 50_000, 55_000, 60_000, 65_000, 70_000, 75_000, 80_000, 90_000, 250_000};
    private static final int[] INGOTS = {2, 4, 6, 6, 8, 8, 10, 10, 12, 12, 14, 16, 16, 18, 18, 20, 20, 22, 22, 32};
    private static final String[] METALS = {"amethyst", "titane", "paladium", "green_paladium", "endium"};

    private static final Map<Job, String[]> UNLOCKS = new EnumMap<>(Map.of(
            Job.MINER, new String[] {
                    "amethyst_pickaxe amethyst_shovel",
                    "cobblebreaker amethyst_hammer amethyst_excavator",
                    "amethyst_cobblebreaker_upgrade",
                    "paladium_furnace titane_pickaxe titane_shovel",
                    "titane_hammer titane_excavator big_obsidian",
                    "titane_cobblebreaker_upgrade amethyst_spike_obsidian pickaxe_pattern hammer_pattern shovel_pattern excavator_pattern axe_pattern sword_pattern broadsword_pattern fastsword_pattern radius_hoe_pattern ingot_pattern block_pattern",
                    "grinder_block grinder_casing_block grinder_frame_block",
                    "paladium_pickaxe paladium_shovel paladium_cobblebreaker_upgrade lava_obsidian",
                    "boom_obsidian paladium_hammer paladium_excavator",
                    "minage_voidstone",
                    "slimepad poisonous_obsidian",
                    "god_pickaxe",
                    "",
                    "green_paladium_pickaxe green_paladium_shovel green_paladium_hammer green_paladium_excavator",
                    "titane_spike_obsidian",
                    "",
                    "paladium_spike_obsidian",
                    "mega_boom_obsidian",
                    "slime_obsidian",
                    "endium_pickaxe endium_shovel endium_helmet endium_chestplate"},
            Job.FARMER, new String[] {
                    "amethyst_radius_hoe amethyst_axe",
                    "amethyst_chest",
                    "amethyst_seedplanter",
                    "titane_radius_hoe titane_axe amethyst_backpack",
                    "eggplant_seeds",
                    "titane_seedplanter",
                    "titane_chest",
                    "paladium_seedplanter chervil_seeds",
                    "titane_backpack",
                    "paladium_chest kiwano_seeds",
                    "paladium_backpack",
                    "paladium_radius_hoe paladium_axe",
                    "fertility_totem",
                    "green_paladium_chest",
                    "fertile_soil orangeblue_seeds",
                    "green_paladium_radius_hoe green_paladium_axe",
                    "green_paladium_backpack",
                    "green_paladium_seedplanter",
                    "money_stone",
                    "endium_chest endium_backpack endium_radius_hoe endium_axe endium_seedplanter"},
            Job.HUNTER, new String[] {
                    "wooden_spike iron_spike",
                    "green_unclaim_finder",
                    "golden_spike diamond_spike",
                    "dynamite palamachine",
                    "hang_glider heal_stick amethyst_small_ring titane_small_ring paladium_small_ring green_paladium_small_ring endium_small_ring",
                    "amethyst_spike amethyst_dynamite",
                    "potion_launcher magnet",
                    "travel_leggings speed_stick titane_dynamite",
                    "orange_unclaim_finder",
                    "travel_boots jump_stick paladium_dynamite",
                    "big_dynamite amethyst_medium_ring titane_medium_ring paladium_medium_ring green_paladium_medium_ring endium_medium_ring",
                    "strength_stick",
                    "",
                    "red_unclaim_finder",
                    "titane_spike",
                    "stick_of_the_gods",
                    "paladium_spike",
                    "amethyst_big_ring titane_big_ring paladium_big_ring green_paladium_big_ring endium_big_ring",
                    "blue_unclaim_finder",
                    "endium_dynamite endium_sword endium_leggings endium_boots"},
            Job.ALCHEMIST, new String[] {
                    "flask_bottle",
                    "slowness_arrow",
                    "poison_arrow",
                    "cauldron_core cauldron_casing",
                    "jump_orb",
                    "angelic_water_bucket sulfuric_water_bucket",
                    "speed_orb",
                    "wither_arrow",
                    "lightning_potion",
                    "heal_orb",
                    "power_potion",
                    "knockback_orb",
                    "crazy_miner_potion",
                    "strength_orb",
                    "corruption_immunity_potion",
                    "mystical_bookshelf",
                    "double_xp_potion",
                    "predator_wither_gem",
                    "thirsty_wither_gem",
                    "supreme_wither_gem"}));

    /** On top of the money and of the paladium. */
    private static final Map<Job, String[]> GIFTS = new EnumMap<>(Map.of(
            Job.MINER, new String[] {"amethyst_pickaxe", "amethyst_cobblebreaker_upgrade", "titane_pickaxe", "big_obsidian 16", "amethyst_spike_obsidian 16", "pickaxe_pattern", "lava_obsidian 32", "boom_obsidian 32", "", "",
                    "poisonous_obsidian 8", "findium 16", "green_paladium_ingot 4", "titane_spike_obsidian 32", "hammer_pattern", "paladium_spike_obsidian 32", "mega_boom_obsidian 16", "slime_obsidian 16", "endium_fragment", "endium_nugget"},
            Job.FARMER, new String[] {"amethyst_axe", "amethyst_chest", "amethyst_seedplanter", "titane_axe", "eggplant_seeds 8", "titane_seedplanter", "titane_chest", "chervil_seeds 8", "", "kiwano_seeds 8",
                    "paladium_chest", "findium 16", "green_paladium_ingot 4", "fertile_soil 8", "orangeblue_seeds 8", "", "green_paladium_chest", "fertile_soil 16", "endium_fragment", "endium_nugget"},
            Job.HUNTER, new String[] {"amethyst_sword", "diamond_spike 16", "dynamite 4", "hang_glider", "amethyst_spike 16", "titane_spike 16", "titane_sword", "", "", "big_dynamite 4",
                    "poisonous_obsidian 8", "findium 16", "green_paladium_ingot 4", "titane_spike 32", "paladium_spike", "paladium_spike 32", "", "", "endium_fragment", "endium_nugget"},
            Job.ALCHEMIST, new String[] {"flask_bottle", "slowness_arrow 16", "poison_arrow 16", "amethyst_pollen 8", "jump_orb", "titane_pollen 8", "speed_orb", "wither_arrow 16", "lightning_potion 4", "heal_orb",
                    "power_potion 2", "findium 16", "green_paladium_ingot 4", "strength_orb", "paladium_pollen 8", "", "double_xp_potion 2", "", "endium_fragment", "endium_nugget"}));

    private static Map<Item, Lock> locks;

    private JobTable() {}

    private static ItemStack stack(String text) {
        String[] parts = text.split(" ");
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(RepalamodMod.MODID, parts[0]));
        return item == null || item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item, parts.length > 1 ? Integer.parseInt(parts[1]) : 1);
    }

    /** The items a step allows. */
    public static List<ItemStack> unlocks(Job job, int step) {
        List<ItemStack> found = new ArrayList<>();
        for (String id : UNLOCKS.get(job)[step - 1].split(" ")) {
            ItemStack stack = stack(id);
            if (!stack.isEmpty()) found.add(stack);
        }
        return found;
    }

    /** The ids of the table that lead to no item. For the tests. */
    public static List<String> unknown() {
        List<String> found = new ArrayList<>();
        for (Map<Job, String[]> table : List.of(UNLOCKS, GIFTS)) for (String[] steps : table.values()) {
            if (steps.length != Job.STEPS) found.add(steps.length + " steps");
            for (String step : steps) for (String id : table == UNLOCKS ? step.split(" ") : new String[] {step}) if (!id.isEmpty() && stack(id).isEmpty()) found.add(id);
        }
        return found;
    }

    @Nullable
    public static Lock lock(Item item) {
        if (locks == null) {
            Map<Item, Lock> found = new HashMap<>();
            for (Job job : Job.values()) for (int step = 1; step <= Job.STEPS; step++) for (ItemStack stack : unlocks(job, step)) found.put(stack.getItem(), new Lock(job, step));
            locks = found;
        }
        return locks.get(item);
    }

    /** What a level gives. Between two steps and past the last one, some money and a few ingots. */
    public static List<ItemStack> gifts(Job job, int level) {
        int step = Job.step(level);
        List<ItemStack> gifts = new ArrayList<>();
        if (Job.levelOfStep(step) == level) {
            gifts.add(new ItemStack(ModItems.PALADIUM_INGOT.get(), INGOTS[step - 1]));
            ItemStack gift = stack(GIFTS.get(job)[step - 1]);
            if (!gift.isEmpty()) gifts.add(gift);
            if (step == Job.STEPS) gifts.add(new ItemStack(ModItems.LEGENDARY_STONE_RANDOM.get()));
        } else if (level > Job.levelOfStep(Job.STEPS) && Profiles.current().is(Toggle.JOB_ENDLESS_GIFTS)) {
            int turn = level % METALS.length;
            // four plain levels, then the rare one
            gifts.add(switch (turn) {
                case 1 -> new ItemStack(ModItems.AMETHYST_INGOT.get(), 16);
                case 2 -> new ItemStack(ModItems.TITANE_INGOT.get(), 12);
                case 3 -> new ItemStack(ModItems.PALADIUM_INGOT.get(), 8);
                case 4 -> new ItemStack(ModItems.GREEN_PALADIUM_INGOT.get(), 2);
                default -> new ItemStack(ModItems.ENDIUM_NUGGET.get());
            });
        }
        return gifts;
    }

    public static long money(int level) {
        int step = Job.step(level);
        if (Job.levelOfStep(step) == level) return MONEY[step - 1];
        if (level < Job.levelOfStep(Job.STEPS)) return 500L * step;
        return Profiles.current().is(Toggle.JOB_ENDLESS_GIFTS) ? 20_000 : 0;
    }
}
