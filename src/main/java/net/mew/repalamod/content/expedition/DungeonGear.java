package net.mew.repalamod.content.expedition;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.backpack.BackpackContainer;
import net.mew.repalamod.content.backpack.BackpackItem;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.NonNullList;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;

/** What to bring to a dungeon: something against its blows, and a bag for its loot. */
public final class DungeonGear {
    /** Pieces of armour count once worn, the Invoker Stone as soon as it is carried. */
    private static final TagKey<Item> PROTECTION = ItemTags.create(RepalamodMod.id("dungeon_protection"));
    private static final TagKey<Item> BAGS = ItemTags.create(RepalamodMod.id("dungeon_backpacks"));

    private DungeonGear() {}

    public static boolean protects(Player player) {
        if (!Profiles.server().is(Toggle.DUNGEON_GEAR)) return true;
        for (ItemStack worn : player.getArmorSlots()) if (worn.is(PROTECTION)) return true;
        return player.getInventory().contains(new ItemStack(ModItems.INVOKER_STONE.get()));
    }

    public static boolean hasBag(Player player) {
        return player.getInventory().contains(BAGS);
    }

    /** Fills the bags first, then the pockets. */
    static void give(Player player, ItemStack prize) {
        for (int i = 0; i < player.getInventory().getContainerSize() && !prize.isEmpty(); i++) {
            ItemStack bag = player.getInventory().getItem(i);
            if (bag.is(BAGS) && bag.getItem() instanceof BackpackItem item) put(bag, item.storageSlots(), prize);
        }
        if (!prize.isEmpty() && !player.getInventory().add(prize)) player.drop(prize, false);
    }

    private static void put(ItemStack bag, int slots, ItemStack prize) {
        if (!prize.getItem().canFitInsideContainerItems()) return;
        NonNullList<ItemStack> held = BackpackContainer.read(bag);
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < slots && !prize.isEmpty(); i++) {
                ItemStack there = held.get(i);
                if (pass == 0 && ItemHandlerHelper.canItemStacksStack(there, prize)) {
                    int moved = Math.min(prize.getCount(), there.getMaxStackSize() - there.getCount());
                    there.grow(moved);
                    prize.shrink(moved);
                } else if (pass == 1 && there.isEmpty()) {
                    held.set(i, prize.split(prize.getMaxStackSize()));
                }
            }
        }
        BackpackContainer.write(bag, held);
    }
}
