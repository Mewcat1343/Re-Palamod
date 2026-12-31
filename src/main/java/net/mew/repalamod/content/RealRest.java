package net.mew.repalamod.content;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Rests counted by the clock of the computer: they go on while the world is closed. Kept by the player and by the item. */
public final class RealRest {
    public static final long MINUTE = 60_000L, HOUR = 60 * MINUTE, DAY = 24 * HOUR;
    private static final String DATA = "repalamod_rests";

    private RealRest() {}

    /** Milliseconds left. A clock set back does not lock anything for longer than {@code rest}. */
    private static long left(@Nullable CompoundTag tag, String key, long rest) {
        long left = tag == null ? 0 : tag.getCompound(DATA).getLong(key) - System.currentTimeMillis();
        return left <= 0 || left > rest ? 0 : left;
    }

    public static long left(ItemStack stack, String key, long rest) {
        return left(stack.getTag(), key, rest);
    }

    public static long left(Player player, ItemStack stack, String key, long rest) {
        return Math.max(left(stack, key, rest), left(player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG), key, rest));
    }

    public static void start(Player player, ItemStack stack, String key, long rest) {
        put(stack.getOrCreateTag(), key, rest);
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        put(kept, key, rest);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
    }

    private static void put(CompoundTag tag, String key, long rest) {
        CompoundTag rests = tag.getCompound(DATA);
        rests.putLong(key, System.currentTimeMillis() + rest);
        tag.put(DATA, rests);
    }

    /** As "23 h 05", "4 min" or "12 s". */
    public static Component text(long left) {
        long seconds = (left + 999) / 1000;
        if (seconds >= 3600) return Component.translatable("rest.repalamod.hours", seconds / 3600, String.format("%02d", seconds % 3600 / 60));
        return seconds >= 60 ? Component.translatable("rest.repalamod.minutes", seconds / 60) : Component.translatable("rest.repalamod.seconds", seconds);
    }
}
