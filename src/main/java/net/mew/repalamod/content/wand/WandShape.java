package net.mew.repalamod.content.wand;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class WandShape {
    private WandShape() {}

    public static List<BlockPos> compute(Level level, BlockPos origin, Direction face, int max) {
        List<BlockPos> result = new ArrayList<>();
        Block reference = level.getBlockState(origin).getBlock();
        if (max <= 0 || reference == Blocks.AIR) return result;

        Direction a = face.getAxis() == Direction.Axis.X ? Direction.UP : Direction.EAST;
        Direction b = face.getAxis() == Direction.Axis.Z ? Direction.UP : Direction.SOUTH;
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(origin);
        seen.add(origin);

        while (!queue.isEmpty() && result.size() < max && seen.size() < 600) {
            BlockPos pos = queue.poll();
            if (level.getBlockState(pos).getBlock() != reference) continue;
            BlockPos front = pos.relative(face);
            if (!level.getBlockState(front).canBeReplaced()) continue;
            result.add(front);
            for (int da = -1; da <= 1; da++) {
                for (int db = -1; db <= 1; db++) {
                    if (da == 0 && db == 0) continue;
                    BlockPos next = pos.relative(a, da).relative(b, db);
                    if (seen.add(next)) queue.add(next);
                }
            }
        }
        return result;
    }

    public static int available(Player player, Item item) {
        if (player.getAbilities().instabuild) return Integer.MAX_VALUE;
        int count = 0;
        Inventory inv = player.getInventory();
        for (ItemStack stack : inv.items) if (stack.is(item)) count += stack.getCount();
        for (ItemStack stack : inv.offhand) if (stack.is(item)) count += stack.getCount();
        return count;
    }

    public static void take(Player player, Item item) {
        Inventory inv = player.getInventory();
        for (ItemStack stack : inv.items) {
            if (stack.is(item)) {
                stack.shrink(1);
                return;
            }
        }
        for (ItemStack stack : inv.offhand) {
            if (stack.is(item)) {
                stack.shrink(1);
                return;
            }
        }
    }
}
