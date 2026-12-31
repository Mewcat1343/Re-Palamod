package net.mew.repalamod.content.golem;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The souls of the dead golems, nine for each player, the same in every guardian keeper. */
public final class GolemKeeper extends SavedData {
    public static final int SLOTS = 9;
    private final Map<UUID, SimpleContainer> stones = new HashMap<>();

    public static GolemKeeper of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(GolemKeeper::load, GolemKeeper::new, "repalamod_golem_keeper");
    }

    public SimpleContainer stones(UUID owner) {
        return stones.computeIfAbsent(owner, id -> {
            SimpleContainer box = new SimpleContainer(SLOTS);
            box.addListener(changed -> setDirty());
            return box;
        });
    }

    /** False when its nine places are taken. */
    boolean keep(UUID owner, ItemStack soul) {
        SimpleContainer box = stones(owner);
        for (int i = 0; i < SLOTS; i++) {
            if (!box.getItem(i).isEmpty()) continue;
            box.setItem(i, soul);
            return true;
        }
        return false;
    }

    private static GolemKeeper load(CompoundTag tag) {
        GolemKeeper keeper = new GolemKeeper();
        for (Tag entry : tag.getList("Players", Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) entry;
            NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(saved, items);
            SimpleContainer box = keeper.stones(saved.getUUID("Id"));
            for (int i = 0; i < SLOTS; i++) box.setItem(i, items.get(i));
        }
        keeper.setDirty(false);
        return keeper;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag players = new ListTag();
        stones.forEach((id, box) -> {
            if (box.isEmpty()) return;
            NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
            for (int i = 0; i < SLOTS; i++) items.set(i, box.getItem(i));
            CompoundTag saved = ContainerHelper.saveAllItems(new CompoundTag(), items);
            saved.putUUID("Id", id);
            players.add(saved);
        });
        tag.put("Players", players);
        return tag;
    }
}
