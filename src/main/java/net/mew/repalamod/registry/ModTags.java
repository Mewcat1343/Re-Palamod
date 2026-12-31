package net.mew.repalamod.registry;

import net.mew.repalamod.RepalamodMod;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** Tags of the mod. Their content is in data/repalamod/tags. */
public final class ModTags {
    public static final TagKey<Block> ENDIUM_CAVE_BLOCK = BlockTags.create(RepalamodMod.id("endium_cave_block"));
    public static final TagKey<Block> LUCKY_BLOCKS = BlockTags.create(RepalamodMod.id("lucky/block"));
    public static final TagKey<Block> LUCKY_DRAWERS = BlockTags.create(RepalamodMod.id("lucky/drawers"));

    public static final TagKey<Item> ENDIUM_CAVE_BLOCK_ITEM = ItemTags.create(RepalamodMod.id("endium_cave_block"));
    /** Pickaxes that mine 3x3. */
    public static final TagKey<Item> HAMMERS = ItemTags.create(RepalamodMod.id("hammers"));
    /** Hammers that mine 3x3x3. */
    public static final TagKey<Item> DEEP_HAMMERS = ItemTags.create(RepalamodMod.id("deep_hammers"));
    /** Shovels that dig 3x3. */
    public static final TagKey<Item> EXCAVATORS = ItemTags.create(RepalamodMod.id("excavators"));
    public static final TagKey<Item> BROADSWORDS = ItemTags.create(RepalamodMod.id("broadswords"));
    public static final TagKey<Item> SEEDPLANTERS = ItemTags.create(RepalamodMod.id("seedplanters"));
    public static final TagKey<Item> BUILDER_WANDS = ItemTags.create(RepalamodMod.id("builder_wands"));
    public static final TagKey<Item> BACKPACKS = ItemTags.create(RepalamodMod.id("backpacks"));

    /** The equipment of the dungeons, the only one that takes a rune. */
    public static final TagKey<Item> DUNGEON_GEAR = ItemTags.create(RepalamodMod.id("dungeon_gear"));
    /** What a keyring holds. */
    public static final TagKey<Item> KEYS = ItemTags.create(RepalamodMod.id("keys"));
    /** What the voidstones destroy when it is picked up. */
    public static final TagKey<Item> VOIDED = ItemTags.create(RepalamodMod.id("voided"));

    private ModTags() {}
}
