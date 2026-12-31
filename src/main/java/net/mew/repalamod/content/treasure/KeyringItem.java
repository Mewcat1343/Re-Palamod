package net.mew.repalamod.content.treasure;

import net.mew.repalamod.registry.ModTags;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Holds the keys in one place, like a bundle. A vault takes from it the last key that opens it. */
public class KeyringItem extends Item {
    public static final int CAPACITY = 64;
    private static final String KEYS = "Keys";

    public KeyringItem(Properties properties) {
        super(properties);
    }

    public static List<ItemStack> keys(ItemStack ring) {
        List<ItemStack> keys = new ArrayList<>();
        if (ring.hasTag()) {
            for (Tag tag : ring.getTag().getList(KEYS, Tag.TAG_COMPOUND)) keys.add(ItemStack.of((CompoundTag) tag));
        }
        keys.removeIf(ItemStack::isEmpty);
        return keys;
    }

    private static void save(ItemStack ring, List<ItemStack> keys) {
        ListTag list = new ListTag();
        for (ItemStack key : keys) if (!key.isEmpty()) list.add(key.save(new CompoundTag()));
        if (list.isEmpty()) ring.removeTagKey(KEYS);
        else ring.getOrCreateTag().put(KEYS, list);
    }

    private static int count(List<ItemStack> keys) {
        return keys.stream().mapToInt(ItemStack::getCount).sum();
    }

    /** Takes what fits out of {@code added}. */
    public static int add(ItemStack ring, ItemStack added) {
        if (!added.is(ModTags.KEYS)) return 0;
        List<ItemStack> keys = keys(ring);
        int taken = Math.min(added.getCount(), CAPACITY - count(keys));
        if (taken <= 0) return 0;
        ItemStack kept = added.split(taken);
        for (ItemStack key : keys) {
            if (kept.isEmpty() || !ItemStack.isSameItemSameTags(key, kept)) continue;
            int moved = Math.min(kept.getCount(), key.getMaxStackSize() - key.getCount());
            key.grow(moved);
            kept.shrink(moved);
        }
        if (!kept.isEmpty()) keys.add(kept);
        save(ring, keys);
        return taken;
    }

    /** One key that {@code wanted} accepts, taken out of the ring, or nothing. */
    public static ItemStack take(ItemStack ring, Predicate<ItemStack> wanted) {
        List<ItemStack> keys = keys(ring);
        for (int i = keys.size() - 1; i >= 0; i--) {
            if (!wanted.test(keys.get(i))) continue;
            ItemStack key = keys.get(i).split(1);
            save(ring, keys);
            return key;
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack removeLast(ItemStack ring) {
        List<ItemStack> keys = keys(ring);
        if (keys.isEmpty()) return ItemStack.EMPTY;
        ItemStack last = keys.remove(keys.size() - 1);
        save(ring, keys);
        return last;
    }

    private static void rattle(Player player) {
        player.playSound(SoundEvents.CHAIN_PLACE, 0.6F, 1.4F);
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack ring, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY || ring.getCount() != 1) return false;
        ItemStack other = slot.getItem();
        if (other.isEmpty()) {
            ItemStack last = removeLast(ring);
            if (last.isEmpty()) return false;
            ItemStack rest = slot.safeInsert(last);
            if (!rest.isEmpty()) add(ring, rest);
        } else {
            if (!other.is(ModTags.KEYS) || !slot.mayPickup(player)) return false;
            ItemStack taken = slot.safeTake(other.getCount(), CAPACITY - count(keys(ring)), player);
            add(ring, taken);
        }
        rattle(player);
        return true;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack ring, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess cursor) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player) || ring.getCount() != 1) return false;
        if (other.isEmpty()) {
            ItemStack last = removeLast(ring);
            if (last.isEmpty()) return false;
            cursor.set(last);
        } else if (add(ring, other) == 0) {
            return false;
        }
        rattle(player);
        return true;
    }

    /** Gives all the keys back. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack ring = player.getItemInHand(hand);
        List<ItemStack> keys = keys(ring);
        if (keys.isEmpty()) return InteractionResultHolder.fail(ring);
        if (!level.isClientSide) {
            save(ring, List.of());
            for (ItemStack key : keys) if (!player.getInventory().add(key)) player.drop(key, false);
        }
        rattle(player);
        return InteractionResultHolder.sidedSuccess(ring, level.isClientSide);
    }

    @Override
    public void onDestroyed(ItemEntity entity) {
        ItemUtils.onContainerDestroyed(entity, keys(entity.getItem()).stream());
    }

    @Override
    public void appendHoverText(ItemStack ring, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        List<ItemStack> keys = keys(ring);
        lines.add(Component.translatable("item.repalamod.keyring.info", count(keys), CAPACITY).withStyle(ChatFormatting.GRAY));
        for (ItemStack key : keys) lines.add(Component.literal(" " + key.getCount() + " x ").append(key.getHoverName()).withStyle(ChatFormatting.DARK_GRAY));
    }
}
