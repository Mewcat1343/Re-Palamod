package net.mew.repalamod.content.golem;

import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.Locale;
import java.util.function.Supplier;

/** What a golem turns a kibble into. Sixty-four blocks of the same metal repair what it wore out. */
public enum GolemMetal {
    IRON(GolemSkill.IRON_MAKER, 10, () -> Items.IRON_INGOT, () -> Items.IRON_BLOCK),
    AMETHYST(GolemSkill.AMETHYST_MAKER, 5, () -> ModItems.AMETHYST_INGOT.get(), () -> ModBlocks.AMETHYST_SET.block().get()),
    TITANE(GolemSkill.TITANE_MAKER, 3, () -> ModItems.TITANE_INGOT.get(), () -> ModBlocks.TITANE_SET.block().get()),
    PALADIUM(GolemSkill.PALADIUM_MAKER, 1, () -> ModItems.PALADIUM_INGOT.get(), () -> ModBlocks.PALADIUM_SET.block().get());

    public static final GolemMetal[] VALUES = values();
    public final GolemSkill skill;
    private final int count;
    private final Supplier<Item> ingot;
    private final Supplier<ItemLike> block;

    GolemMetal(GolemSkill skill, int count, Supplier<Item> ingot, Supplier<ItemLike> block) {
        this.skill = skill;
        this.count = count;
        this.ingot = ingot;
        this.block = block;
    }

    public ItemStack made() {
        return new ItemStack(ingot.get(), count);
    }

    public Item block() {
        return block.get().asItem();
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
