package net.mew.repalamod.content.cave;

import net.mew.repalamod.content.bedrock.Shown;
import net.mew.repalamod.content.machine.MachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** What the two machines for geodes share: the neighbours see whether they work. */
abstract class GeodeMachineEntity extends MachineBlockEntity implements Shown {
    protected int progress;
    protected boolean working;

    protected GeodeMachineEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots) {
        super(type, pos, state, slots);
    }

    static boolean raw(ItemStack stack) {
        return stack.getItem() instanceof GeodeItem geode && !geode.opened;
    }

    protected void working(boolean now) {
        if (now == working) return;
        working = now;
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public String animation() {
        return working ? "on" : "off";
    }

    @Override
    public double size() {
        return 3;
    }

    @Override
    protected void saveMachine(CompoundTag tag) {
        tag.putInt("Progress", progress);
        tag.putBoolean("Working", working);
    }

    @Override
    protected void loadMachine(CompoundTag tag) {
        progress = tag.getInt("Progress");
        working = tag.getBoolean("Working");
    }

    /** Only what is seen from the outside: the items stay with the server. */
    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Working", working);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        working = tag.getBoolean("Working");
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection connection, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) handleUpdateTag(packet.getTag());
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
