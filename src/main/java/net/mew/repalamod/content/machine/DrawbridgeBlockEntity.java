package net.mew.repalamod.content.machine;

import java.util.Arrays;
import net.mew.repalamod.content.faction.FactionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.items.ItemStackHandler;

/**
 * A block laid out leaves its slot, and comes back only if it is still there when the bridge is pulled in: whatever
 * happens to it in between, blocks are neither duplicated nor taken from someone else's wall.
 */
public class DrawbridgeBlockEntity extends BlockEntity implements MenuProvider {
    public static final int LENGTH = 7;
    /** Numbers for the screen: blocks laid out, direction. */
    static final int DATA = 2;
    private static final int TICKS_PER_BLOCK = 2;

    public final ItemStackHandler items = new ItemStackHandler(LENGTH) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return level != null && slot >= extended && accepts(level, worldPosition, stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    /** What was laid out from each slot, or nothing. */
    private final ItemStack[] out = new ItemStack[LENGTH];
    private int extended;
    private int wait;

    public DrawbridgeBlockEntity(BlockPos pos, BlockState state) {
        super(MachineRegistry.DRAWBRIDGE.get(), pos, state);
        Arrays.fill(out, ItemStack.EMPTY);
    }

    /** Plain full blocks only: nothing that holds a content, falls, or cannot be broken. */
    public static boolean accepts(BlockGetter level, BlockPos pos, ItemStack stack) {
        if (stack.hasTag() || !(stack.getItem() instanceof BlockItem item) || item.getBlock() instanceof FallingBlock) return false;
        BlockState state = item.getBlock().defaultBlockState();
        return !state.hasBlockEntity() && state.isCollisionShapeFullBlock(level, pos) && state.getDestroySpeed(level, pos) >= 0;
    }

    ContainerData data() {
        return new ContainerData() {
            @Override
            public int get(int index) {
                return index == 0 ? extended : getBlockState().getValue(DrawbridgeBlock.FACING).get3DDataValue();
            }

            @Override
            public void set(int index, int value) {}

            @Override
            public int getCount() {
                return DATA;
            }
        };
    }

    public int extended() {
        return extended;
    }

    /** Only while the bridge is pulled in. */
    boolean turn(Direction way) {
        if (extended > 0 || level == null) return false;
        level.setBlockAndUpdate(worldPosition, getBlockState().setValue(DrawbridgeBlock.FACING, way));
        return true;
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

    /** An empty slot leaves a hole, unless nothing comes after it. */
    private boolean extend() {
        if (extended >= LENGTH) return false;
        int last = LENGTH - 1;
        while (last >= extended && items.getStackInSlot(last).isEmpty()) last--;
        if (last < extended) return false;
        if (items.getStackInSlot(extended).getItem() instanceof BlockItem item) {
            BlockPos target = at(extended + 1);
            BlockState block = item.getBlock().defaultBlockState();
            if (!level.isLoaded(target) || level.isOutsideBuildHeight(target) || !level.getBlockState(target).canBeReplaced()
                    || !FactionEvents.mayReach(level, worldPosition, target) || !level.isUnobstructed(block, target, CollisionContext.empty())) return false;
            level.setBlockAndUpdate(target, block);
            out[extended] = items.getStackInSlot(extended).copyWithCount(1);
            items.setStackInSlot(extended, ItemStack.EMPTY);
            effect(target, true);
        }
        extended++;
        return true;
    }

    private boolean retract() {
        if (extended == 0) return false;
        BlockPos target = at(extended);
        if (!level.isLoaded(target)) return false;
        extended--;
        ItemStack laid = out[extended];
        out[extended] = ItemStack.EMPTY;
        if (laid.getItem() instanceof BlockItem item && level.getBlockState(target).is(item.getBlock())) {
            level.removeBlock(target, false);
            items.setStackInSlot(extended, laid);
            effect(target, false);
        }
        return true;
    }

    /** Red dust around the block, and the sound of a piston. */
    private void effect(BlockPos at, boolean laid) {
        ((ServerLevel) level).sendParticles(DustParticleOptions.REDSTONE, at.getX() + 0.5D, at.getY() + 0.5D, at.getZ() + 0.5D, 14, 0.4D, 0.4D, 0.4D, 0);
        level.playSound(null, at, laid ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.3F, 0.9F);
    }

    void dropAll() {
        for (int slot = 0; slot < LENGTH; slot++) Block.popResource(level, worldPosition, items.getStackInSlot(slot));
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new DrawbridgeMenu(id, inventory, this);
    }

    private BlockPos at(int distance) {
        return worldPosition.relative(getBlockState().getValue(DrawbridgeBlock.FACING), distance);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
        ListTag laid = new ListTag();
        for (ItemStack stack : out) laid.add(stack.save(new CompoundTag()));
        tag.put("Out", laid);
        tag.putInt("Extended", extended);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        extended = Math.min(LENGTH, tag.getInt("Extended"));
        if (tag.contains("Items")) items.deserializeNBT(tag.getCompound("Items"));
        ListTag laid = tag.getList("Out", Tag.TAG_COMPOUND);
        for (int i = 0; i < LENGTH; i++) out[i] = i < laid.size() ? ItemStack.of(laid.getCompound(i)) : ItemStack.EMPTY;
        // before 0.21 the bridge held up to sixteen blocks of one kind
        if (tag.contains("Stock")) {
            ItemStack stock = ItemStack.of(tag.getCompound("Stock")), kind = ItemStack.of(tag.getCompound("Kind"));
            for (int i = 0; i < extended; i++) out[i] = kind.copy();
            for (int i = extended; i < LENGTH && !stock.isEmpty(); i++) items.setStackInSlot(i, stock.split(1));
        }
    }
}
