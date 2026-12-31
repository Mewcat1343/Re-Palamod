package net.mew.repalamod.content.faction;

import net.mew.repalamod.content.expedition.Expeditions;
import net.mew.repalamod.content.faction.Factions.Answer;
import net.mew.repalamod.content.travel.Combat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** The chest that the members of a faction open from anywhere. One row more every two levels. */
final class FactionChest extends SimpleContainer {
    private static final int MOST_ROWS = 6;
    private static final List<MenuType<ChestMenu>> MENUS = List.of(MenuType.GENERIC_9x1, MenuType.GENERIC_9x2, MenuType.GENERIC_9x3, MenuType.GENERIC_9x4, MenuType.GENERIC_9x5, MenuType.GENERIC_9x6);

    FactionChest() {
        super(MOST_ROWS * 9);
    }

    static int rows(int level) {
        return Math.min(MOST_ROWS, 1 + level / 2);
    }

    CompoundTag save(CompoundTag tag) {
        ListTag items = new ListTag();
        for (int slot = 0; slot < getContainerSize(); slot++) {
            if (getItem(slot).isEmpty()) continue;
            CompoundTag item = getItem(slot).save(new CompoundTag());
            item.putByte("Slot", (byte) slot);
            items.add(item);
        }
        tag.put("Chest", items);
        return tag;
    }

    void load(CompoundTag tag) {
        for (Tag entry : tag.getList("Chest", Tag.TAG_COMPOUND)) {
            CompoundTag item = (CompoundTag) entry;
            int slot = item.getByte("Slot");
            if (slot >= 0 && slot < getContainerSize()) setItem(slot, ItemStack.of(item));
        }
    }

    /** What a menu sees: the rows of the level, while the player is a member. */
    private record Rows(FactionChest chest, Factions factions, Faction faction, int size) implements Container {
        @Override
        public int getContainerSize() {
            return size;
        }

        @Override
        public boolean isEmpty() {
            return chest.isEmpty();
        }

        @Override
        public ItemStack getItem(int slot) {
            return chest.getItem(slot);
        }

        @Override
        public ItemStack removeItem(int slot, int count) {
            return chest.removeItem(slot, count);
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return chest.removeItemNoUpdate(slot);
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            chest.setItem(slot, stack);
        }

        @Override
        public void setChanged() {
            chest.setChanged();
        }

        @Override
        public boolean stillValid(Player player) {
            return factions.of(player) == faction && player instanceof ServerPlayer member && !Combat.fights(member) && Expeditions.of(player) == null;
        }

        @Override
        public void clearContent() {
            chest.clearContent();
        }
    }

    static Answer open(Factions factions, ServerPlayer player) {
        Faction faction = factions.of(player);
        if (faction == null) return Factions.no("no_faction");
        if (Combat.fights(player) || Expeditions.of(player) != null) return Factions.no("chest_busy");
        int rows = rows(faction.level());
        Rows seen = new Rows(faction.chest, factions, faction, rows * 9);
        player.openMenu(new SimpleMenuProvider((int id, Inventory inventory, Player owner) -> new ChestMenu(MENUS.get(rows - 1), id, inventory, seen, rows), Component.translatable("faction.repalamod.chest", faction.name)));
        return Factions.yes("chest_open", rows);
    }
}
