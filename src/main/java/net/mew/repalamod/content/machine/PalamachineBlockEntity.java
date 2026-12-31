package net.mew.repalamod.content.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Joins five items placed around its circle into one, or repairs a ring or a stick. */
public class PalamachineBlockEntity extends MachineBlockEntity {
    public static final int OUTPUT = PalamachineRecipe.INGREDIENTS, SLOTS = OUTPUT + 1;
    private static final int TICKS = 100;

    private int progress;
    /** The recipes are read again only when an ingredient changes. */
    private boolean changed = true;
    private ItemStack making = ItemStack.EMPTY;
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return progress * 100 / TICKS;
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return 1;
        }
    };

    public PalamachineBlockEntity(BlockPos pos, BlockState state) {
        super(MachineRegistry.PALAMACHINE.get(), pos, state, SLOTS);
    }

    @Override
    public ContainerData data() {
        return data;
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        return true;
    }

    @Override
    protected boolean isOutput(int slot) {
        return slot == OUTPUT;
    }

    @Override
    protected void slotChanged(int slot) {
        if (slot != OUTPUT) changed = true;
    }

    @Override
    protected void serverTick(ServerLevel level) {
        if (changed) {
            changed = false;
            ItemStack result = result(level);
            // the work done on something else does not count
            if (!ItemStack.isSameItem(result, making)) progress = 0;
            making = result;
        }
        ItemStack result = making.copy();
        if (result.isEmpty() || !items.insertItem(OUTPUT, result, true).isEmpty()) {
            progress = 0;
            return;
        }
        if (++progress < TICKS) return;
        progress = 0;
        for (int slot = 0; slot < OUTPUT; slot++) items.extractItem(slot, 1, false);
        items.insertItem(OUTPUT, result, false);
        level.playSound(null, worldPosition, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.7F, 1.2F);
    }

    private ItemStack result(Level level) {
        List<ItemStack> stacks = new ArrayList<>();
        for (int slot = 0; slot < OUTPUT; slot++) {
            if (items.getStackInSlot(slot).isEmpty()) return ItemStack.EMPTY;
            stacks.add(items.getStackInSlot(slot));
        }
        for (PalamachineRecipe recipe : level.getRecipeManager().getAllRecipesFor(MachineRegistry.PALAMACHINE_RECIPE.get())) {
            ItemStack result = recipe.result(stacks);
            if (!result.isEmpty()) return result;
        }
        return ItemStack.EMPTY;
    }

    @Override
    protected void saveMachine(CompoundTag tag) {
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadMachine(CompoundTag tag) {
        progress = tag.getInt("Progress");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new PalamachineMenu(id, inventory, items, data, worldPosition);
    }
}
