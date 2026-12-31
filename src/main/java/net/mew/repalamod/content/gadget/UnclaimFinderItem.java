package net.mew.repalamod.content.gadget;

import net.mew.repalamod.content.Details;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.chunk.LevelChunk;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Held in the hand, tells how much is stored around: the more chests and machines in its range, the higher the figure.
 * Its range and its 140 minutes of use come from the wiki. How the server turned chests into a figure is not published:
 * four percent each is a choice of this mod.
 */
public class UnclaimFinderItem extends Item {
    private static final int SECONDS = 140 * 60, PERCENT_PER_CONTAINER = 4;
    private final int radius;

    /** {@code radius} in chunks around the one of the player: 0 for a single chunk, 3 for a square of 49. */
    public UnclaimFinderItem(Properties properties, int radius) {
        super(properties.durability(SECONDS));
        this.radius = radius;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel world) || level.getGameTime() % 20 != 0) return;
        if (!selected && player.getOffhandItem() != stack || !Profiles.server().is(Toggle.GADGETS)) return;
        int percent = Math.min(100, containers(world, player.chunkPosition()) * PERCENT_PER_CONTAINER);
        ChatFormatting color = percent == 0 ? ChatFormatting.GRAY : percent < 34 ? ChatFormatting.GREEN : percent < 67 ? ChatFormatting.GOLD : ChatFormatting.RED;
        player.displayClientMessage(Component.translatable("message.repalamod.unclaim_finder", percent).withStyle(color), true);
        stack.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(selected ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND));
    }

    /** Only looks at chunks that are already loaded. */
    private int containers(ServerLevel level, ChunkPos center) {
        int found = 0;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(center.x + x, center.z + z);
                if (chunk == null) continue;
                for (BlockEntity block : chunk.getBlockEntities().values()) {
                    if (block instanceof Container) found++;
                }
            }
        }
        return found;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !newStack.is(oldStack.getItem());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        int side = 2 * radius + 1;
        lines.add(Details.line("tooltip.repalamod.unclaim_finder", side * side));
    }
}
