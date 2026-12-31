package net.mew.repalamod.content.drawer;

import net.mew.repalamod.content.machine.MachineRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Many stacks of a single item. */
public class DrawerEntity extends BlockEntity implements IItemHandler {
    public static final int BASE = 32, MAX_UPGRADES = 4;
    private static final String KIND = "Kind", COUNT = "Count", UPGRADES = "Upgrades";

    /** What it holds, as a stack of one. Empty when there is nothing. */
    private ItemStack kind = ItemStack.EMPTY;
    private int count;
    private final List<ItemStack> upgrades = new ArrayList<>();
    private LazyOptional<IItemHandler> handler = LazyOptional.of(() -> this);

    public DrawerEntity(BlockPos pos, BlockState state) {
        super(MachineRegistry.DRAWER.get(), pos, state);
    }

    public ItemStack kind() {
        return kind;
    }

    public int count() {
        return count;
    }

    public List<ItemStack> upgrades() {
        return List.copyOf(upgrades);
    }

    private int stacks() {
        return BASE + upgrades.stream().mapToInt(DrawerEntity::stacks).sum();
    }

    private static int stacks(ItemStack upgrade) {
        return upgrade.getItem() instanceof DrawerUpgradeItem item ? item.stacks : 0;
    }

    public int room() {
        return stacks() * (kind.isEmpty() ? 64 : kind.getMaxStackSize());
    }

    public int signal() {
        return count == 0 ? 0 : 1 + (int) (14L * count / room());
    }

    /** What is left of the stack. Containers with something inside stay out: they would hide a whole store in a drawer. */
    public ItemStack put(ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !accepts(stack)) return stack;
        int room = (kind.isEmpty() ? stacks() * stack.getMaxStackSize() : room()) - count, moved = Math.min(room, stack.getCount());
        if (moved <= 0) return stack;
        if (!simulate) {
            if (kind.isEmpty()) kind = ItemHandlerHelper.copyStackWithSize(stack, 1);
            count += moved;
            changed();
        }
        return ItemHandlerHelper.copyStackWithSize(stack, stack.getCount() - moved);
    }

    private boolean accepts(ItemStack stack) {
        return kind.isEmpty() ? stack.getItem().canFitInsideContainerItems() && stack.getTagElement("BlockEntityTag") == null : ItemHandlerHelper.canItemStacksStack(kind, stack);
    }

    public ItemStack take(int wanted, boolean simulate) {
        int moved = Math.min(Math.min(wanted, count), kind.getMaxStackSize());
        if (moved <= 0) return ItemStack.EMPTY;
        ItemStack taken = ItemHandlerHelper.copyStackWithSize(kind, moved);
        if (!simulate) {
            count -= moved;
            if (count == 0) kind = ItemStack.EMPTY;
            changed();
        }
        return taken;
    }

    boolean addUpgrade(ItemStack upgrade) {
        if (upgrades.size() >= MAX_UPGRADES) return false;
        upgrades.add(ItemHandlerHelper.copyStackWithSize(upgrade, 1));
        changed();
        return true;
    }

    /** The last one, or nothing when the drawer would overflow without it. */
    ItemStack removeUpgrade() {
        if (upgrades.isEmpty()) return ItemStack.EMPTY;
        ItemStack last = upgrades.get(upgrades.size() - 1);
        if (count > (long) (stacks() - stacks(last)) * kind.getMaxStackSize()) return ItemStack.EMPTY;
        upgrades.remove(upgrades.size() - 1);
        changed();
        return last;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    // --- Hoppers and pipes ---------------------------------------------------------------------------------------------

    @Override
    public int getSlots() {
        return 1;
    }

    @Override
    public @NotNull ItemStack getStackInSlot(int slot) {
        return count == 0 ? ItemStack.EMPTY : ItemHandlerHelper.copyStackWithSize(kind, count);
    }

    @Override
    public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
        return put(stack, simulate);
    }

    @Override
    public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
        return take(amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        return room();
    }

    @Override
    public boolean isItemValid(int slot, @NotNull ItemStack stack) {
        return accepts(stack);
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
        return capability == ForgeCapabilities.ITEM_HANDLER ? handler.cast() : super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        handler.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        handler = LazyOptional.of(() -> this);
    }

    // --- Saved, sent, and kept in the item ----------------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        // nothing for an empty drawer: its item stacks with the new ones
        if (count > 0) {
            tag.put(KIND, kind.save(new CompoundTag()));
            tag.putInt(COUNT, count);
        }
        if (upgrades.isEmpty()) return;
        ListTag list = new ListTag();
        for (ItemStack upgrade : upgrades) list.add(upgrade.save(new CompoundTag()));
        tag.put(UPGRADES, list);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        upgrades.clear();
        for (Tag entry : tag.getList(UPGRADES, Tag.TAG_COMPOUND)) {
            ItemStack upgrade = ItemStack.of((CompoundTag) entry);
            if (upgrade.getItem() instanceof DrawerUpgradeItem && upgrades.size() < MAX_UPGRADES) upgrades.add(upgrade);
        }
        kind = ItemStack.of(tag.getCompound(KIND));
        count = kind.isEmpty() ? 0 : Mth.clamp(tag.getInt(COUNT), 0, room());
        if (count == 0) kind = ItemStack.EMPTY;
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
