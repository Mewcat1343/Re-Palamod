package net.mew.repalamod.content.mount;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** A mount kept in a stone: grey while it is wild, pink once a stable has tamed it. An empty one holds any of the three. */
public class MountGemItem extends Item {
    private static final String TAG = "Mount";

    public MountGemItem(Properties properties) {
        super(properties);
    }

    public ItemStack of(MountData data) {
        ItemStack stack = new ItemStack(this);
        stack.addTagElement(TAG, data.save());
        return stack;
    }

    @Nullable
    public static MountData read(ItemStack stack) {
        return stack.getTagElement(TAG) == null ? null : MountData.load(stack.getTagElement(TAG));
    }

    static MountData open(ItemStack stack, RandomSource random) {
        MountData data = read(stack);
        return data == null ? MountData.any(random) : data;
    }

    public static boolean isTame(ItemStack stack) {
        return stack.getTagElement(TAG) != null && stack.getTagElement(TAG).getBoolean("Tame");
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        MountData data = read(stack);
        if (data == null) return;
        lines.add(Component.translatable("mount.repalamod.gem." + (data.tame ? "tame" : "wild"), data.kind.title()).withStyle(ChatFormatting.GRAY));
        if (!data.tame) return;
        if (!data.name.isEmpty()) lines.add(Component.translatable("mount.repalamod.gem.name", data.name).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("mount.repalamod.gem.level", data.level(), data.shared).withStyle(ChatFormatting.GRAY));
        if (data.wounded) lines.add(Component.translatable("mount.repalamod.wounded").withStyle(ChatFormatting.RED));
    }
}
