package net.mew.repalamod.content.alchemy;

import net.mew.repalamod.content.job.JobEvents;
import net.mew.repalamod.content.job.JobSources;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.content.treasure.FlaskItem;
import net.mew.repalamod.content.milestone.Milestones;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fluids.FluidStack;

/** The flask under the tap, and what the tap has already given. */
public class ExtractorEntity extends BlockEntity {
    /** A flask fills in six steps, one every 11 ticks. */
    public static final int STEPS = 6, STEP_TICKS = 11;

    private ItemStack flask = ItemStack.EMPTY;
    private int damage, timer, drawn;

    public ExtractorEntity(BlockPos pos, BlockState state) {
        super(MachineRegistry.EXTRACTOR.get(), pos, state);
    }

    public ItemStack flask() {
        return flask;
    }

    public int damage() {
        return damage;
    }

    void setDamage(int damage) {
        this.damage = damage;
        setChanged();
    }

    void hang(ItemStack stack) {
        flask = stack;
        timer = 0;
        changed();
    }

    /** The alchemist is paid when the flask is taken. */
    ItemStack take(ServerPlayer player) {
        ItemStack taken = flask;
        if (drawn > 0) {
            JobEvents.pay(player, JobSources.find(JobSources.Way.SAP, null), drawn);
            Milestones.reach(player, "sap");
        }
        drawn = 0;
        flask = ItemStack.EMPTY;
        changed();
        return taken;
    }

    void tick() {
        BlockPos at = worldPosition.relative(getBlockState().getValue(ExtractorBlock.FACING).getOpposite());
        BlockState log = level.getBlockState(at);
        Sap sap = Sap.of(log);
        int held = FlaskItem.fluid(flask).getAmount(), next = Math.min(FlaskItem.CAPACITY, FlaskItem.CAPACITY * (Math.round(held * STEPS / (float) FlaskItem.CAPACITY) + 1) / STEPS);
        boolean running = sap != null && held < FlaskItem.CAPACITY && FlaskItem.fill(flask, new FluidStack(sap.fluid(), next - held), true) > 0;
        if (running != getBlockState().getValue(ExtractorBlock.RUNNING)) level.setBlock(worldPosition, getBlockState().setValue(ExtractorBlock.RUNNING, running), Block.UPDATE_CLIENTS);
        if (!running || ++timer < STEP_TICKS) return;
        timer = 0;
        FlaskItem.fill(flask, new FluidStack(sap.fluid(), next - held), false);
        TappedLogBlock.draw(level, at, log, sap);
        drawn++;
        changed();
        if (next >= FlaskItem.CAPACITY) level.playSound(null, worldPosition, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 1.0F);
        if (++damage < ExtractorBlock.USES) return;
        level.playSound(null, worldPosition, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 0.8F, 1.0F);
        level.removeBlock(worldPosition, false);
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!flask.isEmpty()) tag.put("Flask", flask.save(new CompoundTag()));
        tag.putInt("Damage", damage);
        tag.putInt("Drawn", drawn);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        flask = ItemStack.of(tag.getCompound("Flask"));
        damage = tag.getInt("Damage");
        drawn = tag.getInt("Drawn");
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
