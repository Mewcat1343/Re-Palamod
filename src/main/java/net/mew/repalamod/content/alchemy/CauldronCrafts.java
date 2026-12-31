package net.mew.repalamod.content.alchemy;

import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;

/** What things thrown together into a hot cauldron become, as on Paladium. */
public final class CauldronCrafts {
    public record Craft(List<Item> thrown, ItemStack result) {}

    private static List<Craft> crafts;

    private CauldronCrafts() {}

    public static List<Craft> all() {
        if (crafts != null) return crafts;
        crafts = new ArrayList<>();
        for (Sap sap : Sap.values()) if (sap.wood().shinyLog() != null) add(sap.wood().shinyLog().get(), 2, ModItems.LIGHTNING_POTION.get(), sap.wood().log().get());
        add(Items.GUNPOWDER, 3, Items.GLOWSTONE_DUST);
        add(ModBlocks.WATER_BIRCH_SAPLING.get(), 1, Items.BIRCH_SAPLING, Items.CLAY);
        return crafts;
    }

    private static void add(ItemLike result, int count, ItemLike... thrown) {
        crafts.add(new Craft(List.of(thrown).stream().map(ItemLike::asItem).toList(), new ItemStack(result, count)));
    }

    /** Uses up one of each thing of the first craft these items allow, and gives its result. */
    static ItemStack make(List<ItemEntity> items) {
        for (Craft craft : all()) {
            List<ItemEntity> used = new ArrayList<>();
            for (Item wanted : craft.thrown) items.stream().filter(item -> item.isAlive() && item.getItem().is(wanted)).findFirst().ifPresent(used::add);
            if (used.size() < craft.thrown.size()) continue;
            used.forEach(CauldronCrafts::use);
            return craft.result.copy();
        }
        return ItemStack.EMPTY;
    }

    static void use(ItemEntity thrown) {
        ItemStack left = thrown.getItem().copy();
        left.shrink(1);
        if (left.isEmpty()) thrown.discard();
        else thrown.setItem(left);
    }
}
