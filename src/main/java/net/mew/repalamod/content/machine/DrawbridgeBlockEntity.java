package net.mew.repalamod.content.machine;

import net.mew.repalamod.content.faction.FactionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * A block laid out leaves the stock, and comes back only if it is still there when the bridge is pulled in: whatever
 * happens to it in between, blocks are neither duplicated nor taken from someone else's wall.
 */
public class DrawbridgeBlockEntity extends BlockEntity {
    public static final int LENGTH = 16;
    private static final int TICKS_PER_BLOCK = 4;

    private ItemStack stock = ItemStack.EMPTY;
    /** The kind of block being laid out, kept while the stock is empty. */
    private ItemStack kind = ItemStack.EMPTY;
    private int extended;
    private int wait;

    public DrawbridgeBlockEntity(BlockPos pos, BlockState state) {
        super(MachineRegistry.DRAWBRIDGE.get(), pos, state);
    }

    /** Plain full blocks only: nothing that holds a content, falls, or cannot be broken. */
    public static boolean accepts(BlockGetter level, BlockPos pos, ItemStack stack) {
        if (stack.hasTag() || !(stack.getItem() instanceof BlockItem item) || item.getBlock() instanceof FallingBlock) return false;
        BlockState state = item.getBlock().defaultBlockState();
        return !state.hasBlockEntity() && state.isCollisionShapeFullBlock(level, pos) && state.getDestroySpeed(level, pos) >= 0;
    }

    public ItemStack insert(ItemStack stack) {
        if (extended > 0 && !ItemStack.isSameItem(kind, stack) || !stock.isEmpty() && !ItemStack.isSameItem(stock, stack)) return stack;
        int moved = Math.min(stack.getCount(), LENGTH - extended - stock.getCount());
        if (moved <= 0) return stack;
        kind = stack.copyWithCount(1);
        stock = stack.copyWithCount(stock.getCount() + moved);
        setChanged();
        return ItemHandlerHelper.copyStackWithSize(stack, stack.getCount() - moved);
    }

    public ItemStack take() {
        ItemStack taken = stock;
        stock = ItemStack.EMPTY;
        setChanged();
        return taken;
    }

    public int extended() {
        return extended;
    }

    void serverTick() {
        if (wait > 0) {
            wait--;
            return;
        }
        boolean moved = level.hasNeighborSignal(worldPosition) ? extend() : retract();
        if (!moved) return;
        wait = TICKS_PER_BLOCK - 1;
        setChanged();
    }

    private boolean extend() {
        if (stock.isEmpty() || extended >= LENGTH || !(kind.getItem() instanceof BlockItem item)) return false;
        BlockPos target = at(extended + 1);
        BlockState block = item.getBlock().defaultBlockState();
        if (!level.isLoaded(target) || level.isOutsideBuildHeight(target) || !level.getBlockState(target).canBeReplaced()
                || !FactionEvents.mayReach(level, worldPosition, target) || !level.isUnobstructed(block, target, CollisionContext.empty())) return false;
        level.setBlockAndUpdate(target, block);
        stock.shrink(1);
        extended++;
        sound(true);
        return true;
    }

    private boolean retract() {
        if (extended == 0) return false;
        BlockPos target = at(extended);
        if (!level.isLoaded(target)) return false;
        extended--;
        if (kind.getItem() instanceof BlockItem item && level.getBlockState(target).is(item.getBlock())) {
            level.removeBlock(target, false);
            stock = kind.copyWithCount(stock.getCount() + 1);
            sound(false);
        }
        return true;
    }

    private BlockPos at(int distance) {
        return worldPosition.relative(getBlockState().getValue(DrawbridgeBlock.FACING), distance);
    }

    private void sound(boolean out) {
        level.playSound(null, worldPosition, out ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.4F, 0.8F);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Stock", stock.save(new CompoundTag()));
        tag.put("Kind", kind.save(new CompoundTag()));
        tag.putInt("Extended", extended);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        stock = ItemStack.of(tag.getCompound("Stock"));
        kind = ItemStack.of(tag.getCompound("Kind"));
        extended = tag.getInt("Extended");
    }
}
