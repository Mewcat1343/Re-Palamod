package net.mew.repalamod.content.chest;

import net.mew.repalamod.content.backpack.BackpackLayout;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestLidController;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.LidBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class MetalChestBlockEntity extends RandomizableContainerBlockEntity implements LidBlockEntity {
    private static final int LID_EVENT = 1;
    private final ChestLidController lid = new ChestLidController();
    private final ContainerOpenersCounter openers = new ContainerOpenersCounter() {
        @Override
        protected void onOpen(Level level, BlockPos pos, BlockState state) {
            sound(SoundEvents.CHEST_OPEN);
        }

        @Override
        protected void onClose(Level level, BlockPos pos, BlockState state) {
            sound(SoundEvents.CHEST_CLOSE);
        }

        @Override
        protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int before, int after) {
            level.blockEvent(pos, state.getBlock(), LID_EVENT, after);
        }

        @Override
        protected boolean isOwnContainer(Player player) {
            return player.containerMenu instanceof MetalChestMenu menu && menu.container() == MetalChestBlockEntity.this;
        }
    };
    private NonNullList<ItemStack> items;

    public MetalChestBlockEntity(BlockPos pos, BlockState state) {
        this(MachineRegistry.METAL_CHEST.get(), pos, state);
    }

    protected MetalChestBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
    }

    @Override
    public final int getContainerSize() {
        return getBlockState().getBlock() instanceof MetalChestBlock chest ? chest.slots : 0;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new MetalChestMenu(id, inventory, this, new BackpackLayout(getContainerSize(), 0));
    }

    private void sound(SoundEvent sound) {
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 0.5F, level.random.nextFloat() * 0.1F + 0.8F);
    }

    void animate() {
        lid.tickLid();
    }

    @Override
    public boolean triggerEvent(int event, int value) {
        if (event != LID_EVENT) return super.triggerEvent(event, value);
        lid.shouldBeOpen(value > 0);
        return true;
    }

    @Override
    public float getOpenNess(float partialTick) {
        return lid.getOpenness(partialTick);
    }

    @Override
    public void startOpen(Player player) {
        if (!remove && !player.isSpectator()) openers.incrementOpeners(player, level, worldPosition, getBlockState());
    }

    @Override
    public void stopOpen(Player player) {
        if (!remove && !player.isSpectator()) openers.decrementOpeners(player, level, worldPosition, getBlockState());
    }

    void recheckOpen() {
        if (!remove) openers.recheckOpeners(level, worldPosition, getBlockState());
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!trySaveLootTable(tag)) ContainerHelper.saveAllItems(tag, items);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        if (!tryLoadLootTable(tag)) ContainerHelper.loadAllItems(tag, items);
    }
}
