package net.mew.repalamod.content.gadget;

import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.mew.repalamod.content.Details;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Held in the hand, tells on the screen what is around: one percent for each block that can hold items, or whether there
 * is a spawner. Each harpagophytum planted there hides one percent. That figure and its 150 minutes of use are those of Paladium.
 */
public class FinderItem extends Item {
    private static final int SECONDS = 150 * 60;
    /** The side of the zone, in chunks. */
    public final int side;
    /** The colour of its figure, or 0 for the one that looks for spawners. */
    public final int color;

    public FinderItem(Properties properties, int side, int color) {
        super(properties.durability(SECONDS));
        this.side = side;
        this.color = color;
    }

    public boolean findsSpawners() {
        return color == 0;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!(entity instanceof ServerPlayer player) || level.getGameTime() % 20 != 0 || !selected && player.getOffhandItem() != stack || !Profiles.server().is(Toggle.GADGETS)) return;
        stack.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(selected ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND));
    }

    /** What it counts in the chunks that are loaded: the containers, or the spawners. */
    public int count(Level level, ChunkPos center) {
        int found = 0, from = -(side / 2);
        for (int x = from; x < from + side; x++) {
            for (int z = from; z < from + side; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(center.x + x, center.z + z);
                if (chunk == null) continue;
                for (BlockEntity block : chunk.getBlockEntities().values()) if (findsSpawners() ? block instanceof SpawnerBlockEntity : block instanceof Container) found++;
                if (!findsSpawners()) found -= flowers(chunk);
            }
        }
        return Math.max(0, found);
    }

    private static int flowers(LevelChunk chunk) {
        int[] flowers = new int[1];
        for (LevelChunkSection section : chunk.getSections()) {
            if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(ModBlocks.HARPAGOPHYTUM.get()))) continue;
            section.getStates().count((state, count) -> {
                if (state.is(ModBlocks.HARPAGOPHYTUM.get())) flowers[0] += count;
            });
        }
        return flowers[0];
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !newStack.is(oldStack.getItem());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        if (!findsSpawners()) lines.add(Details.line("tooltip.repalamod.unclaim_finder", side, side));
    }
}
