package net.mew.repalamod.content.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Slots, saving, hoppers and screen of a machine. Each machine only says which slot takes what, and what a tick does. */
public abstract class MachineBlockEntity extends BlockEntity implements MenuProvider {
    public final ItemStackHandler items;
    private final IItemHandler automation;
    private LazyOptional<IItemHandler> handler;

    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots) {
        super(type, pos, state);
        items = new ItemStackHandler(slots) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
                slotChanged(slot);
            }

            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                return accepts(slot, stack);
            }

            @Override
            public int getSlotLimit(int slot) {
                return slotLimit(slot);
            }
        };
        automation = new Automation();
        handler = LazyOptional.of(() -> automation);
    }

    protected abstract void serverTick(ServerLevel level);

    /** Progress and counters shown by the screen. */
    public abstract ContainerData data();

    /** What can be put in a slot. The machine itself is held to it too. */
    protected abstract boolean accepts(int slot, ItemStack stack);

    protected abstract boolean isOutput(int slot);

    /** Slots hoppers leave alone: upgrades, for example. */
    protected boolean byHandOnly(int slot) {
        return false;
    }

    protected int slotLimit(int slot) {
        return 64;
    }

    protected void slotChanged(int slot) {}

    protected abstract void saveMachine(CompoundTag tag);

    protected abstract void loadMachine(CompoundTag tag);

    void dropContent() {
        for (int slot = 0; slot < items.getSlots(); slot++) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), items.getStackInSlot(slot));
            items.setStackInSlot(slot, ItemStack.EMPTY); // a screen still open on this machine must not find them
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
        saveMachine(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        CompoundTag saved = tag.getCompound("Items").copy();
        saved.putInt("Size", items.getSlots());
        items.deserializeNBT(saved);
        loadMachine(tag);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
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
        handler = LazyOptional.of(() -> automation);
    }

    /** What hoppers see: they fill the inputs and empty the outputs. */
    private final class Automation implements IItemHandler {
        @Override
        public int getSlots() {
            return items.getSlots();
        }

        @NotNull
        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @NotNull
        @Override
        public ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
            return isOutput(slot) || byHandOnly(slot) ? stack : items.insertItem(slot, stack, simulate);
        }

        @NotNull
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return isOutput(slot) ? items.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return !isOutput(slot) && !byHandOnly(slot) && items.isItemValid(slot, stack);
        }
    }
}
