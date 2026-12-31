package net.mew.repalamod.content.job;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * What pays experience, how much, and between which steps of the job. The figures of the miner are those of the wiki and
 * the first steps those of the Bedrock tables. The other figures, and the last steps, are choices of this mod.
 */
public final class JobSources {
    public enum Way { BREAK, HARVEST, KILL, BREED, CRAFT, SMELT, BREW, POLLEN, CAULDRON, SAP, BOSS }

    /** {@code target}: a block, a creature or an item, or a tag with its #. */
    public record Source(Job job, Way way, String target, String icon, int experience, int from, int to) {
        public boolean open(int step) {
            return step >= from && step <= to;
        }

        public int pays(int level) {
            return open(Job.step(level)) ? experience : 0;
        }

        public ItemStack stack() {
            if (way == Way.KILL) {
                EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(target));
                Item egg = type == null ? null : ForgeSpawnEggItem.fromEntityType(type);
                if (egg != null && icon.isEmpty()) return new ItemStack(egg);
            }
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(icon.isEmpty() ? target : icon));
            return new ItemStack(item == null ? Items.PAPER : item);
        }

        public Component name() {
            return switch (way) {
                case BREAK, HARVEST, CRAFT, SMELT -> stack().getHoverName();
                case KILL -> ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(target)).getDescription();
                default -> Component.translatable("jobs.repalamod.source." + way.name().toLowerCase(java.util.Locale.ROOT));
            };
        }
    }

    private static final int END = Job.STEPS;
    public static final List<Source> ALL = new ArrayList<>();

    static {
        ore("coal", "minecraft:coal_ore", 9, 1, 8);
        ore("copper", "minecraft:copper_ore", 9, 1, 8);
        ore("quartz", "minecraft:nether_quartz_ore", 9, 1, 8);
        ore("iron", "minecraft:iron_ore", 16, 1, 10);
        add(Job.MINER, Way.BREAK, "#repalamod:geodes", "repalamod:common_geode", 28, 1, END);
        add(Job.MINER, Way.HARVEST, "repalamod:xp_bush", "", 17, 1, 12);
        ore("xp", "repalamod:xp_ore", 17, 1, 12);
        ore("redstone", "minecraft:redstone_ore", 18, 1, 12);
        ore("lapis", "minecraft:lapis_ore", 18, 1, 12);
        ore("gold", "minecraft:gold_ore", 26, 1, 14);
        ore("amethyst", "repalamod:amethyst_ore", 36, 1, 14);
        ore("emerald", "minecraft:emerald_ore", 43, 3, END);
        ore("diamond", "minecraft:diamond_ore", 50, 3, END);
        ore("titane", "repalamod:titane_ore", 43, 6, 17);
        ore("paladium", "repalamod:paladium_ore", 64, 8, END);
        ore("netherite_scrap", "minecraft:ancient_debris", 100, 10, END);
        ore("findium", "repalamod:findium_ore", 90, 12, END);
        ore("trixium", "repalamod:trixium_ore", 120, 13, END);
        ore("invoker", "repalamod:invoker_ore", 105, 14, END);
        ore("green_paladium", "repalamod:green_paladium_ore", 135, 15, END);
        ore("endium", "repalamod:deepslate_endium_fragment_ore", 300, 18, END);
        for (String metal : new String[] {"amethyst", "titane", "paladium", "green_paladium", "endium"}) add(Job.MINER, Way.CRAFT, "repalamod:compressed_" + metal, "", 40, 5, END);

        for (String crop : new String[] {"wheat wheat", "carrots carrot", "potatoes potato", "beetroots beetroot"}) add(Job.FARMER, Way.BREAK, "minecraft:" + crop.split(" ")[0], "minecraft:" + crop.split(" ")[1], 4, 1, 8);
        add(Job.FARMER, Way.BREAK, "minecraft:cocoa", "minecraft:cocoa_beans", 4, 1, 10);
        add(Job.FARMER, Way.BREED, "", "minecraft:wheat", 10, 1, END);
        add(Job.FARMER, Way.BREAK, "minecraft:nether_wart", "minecraft:nether_wart", 5, 3, 12);
        add(Job.FARMER, Way.BREAK, "repalamod:eggplant_crop", "repalamod:eggplant", 10, 5, 14);
        add(Job.FARMER, Way.BREAK, "minecraft:pumpkin", "", 6, 7, 16);
        add(Job.FARMER, Way.BREAK, "minecraft:melon", "", 6, 7, 16);
        add(Job.FARMER, Way.BREAK, "repalamod:chervil_crop", "repalamod:chervil", 14, 8, 17);
        add(Job.FARMER, Way.SMELT, "minecraft:baked_potato", "", 3, 9, END);
        add(Job.FARMER, Way.BREAK, "repalamod:kiwano_crop", "repalamod:kiwano", 18, 10, END);
        add(Job.FARMER, Way.CRAFT, "minecraft:bread", "", 6, 11, END);
        add(Job.FARMER, Way.CRAFT, "minecraft:pumpkin_pie", "", 12, 14, END);
        add(Job.FARMER, Way.BREAK, "repalamod:orangeblue_crop", "repalamod:orangeblue", 25, 15, END);
        add(Job.FARMER, Way.BREAK, "minecraft:sugar_cane", "", 3, 17, END);

        for (String animal : new String[] {"cow", "chicken", "pig", "sheep", "rabbit"}) add(Job.HUNTER, Way.KILL, "minecraft:" + animal, "", 8, 1, 8);
        for (String monster : new String[] {"zombie", "skeleton", "spider", "husk", "stray", "drowned", "cave_spider"}) add(Job.HUNTER, Way.KILL, "minecraft:" + monster, "", 14, 3, 16);
        for (String monster : new String[] {"creeper", "bat"}) add(Job.HUNTER, Way.KILL, "minecraft:" + monster, "", 18, 7, 18);
        add(Job.HUNTER, Way.KILL, "minecraft:blaze", "", 28, 11, END);
        add(Job.HUNTER, Way.KILL, "minecraft:wither_skeleton", "", 35, 12, END);
        add(Job.HUNTER, Way.KILL, "minecraft:enderman", "", 40, 14, END);
        add(Job.HUNTER, Way.KILL, "minecraft:wither", "minecraft:nether_star", 2000, 17, END);
        add(Job.HUNTER, Way.BOSS, "", "minecraft:dragon_head", 1500, 1, END);

        add(Job.ALCHEMIST, Way.BREW, "", "minecraft:brewing_stand", 25, 1, END);
        add(Job.ALCHEMIST, Way.POLLEN, "", "repalamod:amethyst_pollen", 25, 1, END);
        add(Job.ALCHEMIST, Way.CAULDRON, "", "repalamod:cauldron_core", 40, 4, END);
        add(Job.ALCHEMIST, Way.SAP, "", "repalamod:extractor", 5, 1, END);
    }

    private JobSources() {}

    private static void ore(String tag, String icon, int experience, int from, int to) {
        add(Job.MINER, Way.BREAK, "#forge:ores/" + tag, icon, experience, from, to);
    }

    private static void add(Job job, Way way, String target, String icon, int experience, int from, int to) {
        ALL.add(new Source(job, way, target, icon, experience, from, to));
    }

    @Nullable
    public static Source block(BlockState state) {
        String id = String.valueOf(ForgeRegistries.BLOCKS.getKey(state.getBlock()));
        for (Source source : ALL) {
            if (source.way == Way.BREAK && (source.target.charAt(0) == '#' ? state.is(TagKey.<Block>create(Registries.BLOCK, new ResourceLocation(source.target.substring(1)))) : source.target.equals(id))) return source;
        }
        return null;
    }

    @Nullable
    public static Source find(Way way, @Nullable ResourceLocation id) {
        for (Source source : ALL) if (source.way == way && (source.target.isEmpty() || source.target.equals(String.valueOf(id)))) return source;
        return null;
    }
}
