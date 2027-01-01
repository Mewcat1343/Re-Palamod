package net.mew.repalamod.content.cave;

import net.mew.repalamod.content.bedrock.Shown;
import net.mew.repalamod.content.machine.MachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** What the two machines for geodes share: the neighbours see whether they work. */
public abstract class GeodeMachineEntity extends MachineBlockEntity implements Shown {
    /** When the geode cracks, on a scale from 0 to 1, and when it is open and let go. */
    private static final float[] BLOWS = {0.28F, 0.41F, 0.54F, 0.67F, 0.8F};
    public static final float OPENED = 0.86F;

    protected int progress;
    protected boolean working;
    /** For the client: when its animation began. */
    private long since;

    protected GeodeMachineEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots) {
        super(type, pos, state, slots);
    }

    static boolean raw(ItemStack stack) {
        return stack.getItem() instanceof GeodeItem geode && !geode.opened;
    }

    /** How many times it has been struck. */
    public static int blows(float progress) {
        int blows = 0;
        while (blows < BLOWS.length && progress >= BLOWS[blows]) blows++;
        return blows;
    }

    /** One more tick: at each blow a dry click, and shards that fall. */
    protected void strike(ServerLevel level, int time, ItemStack geode) {
        progress++;
        if (geode.isEmpty() || blows(progress / (float) time) == blows((progress - 1) / (float) time)) return;
        level.playSound(null, worldPosition, SoundEvents.STONE_BUTTON_CLICK_OFF, SoundSource.BLOCKS, 0.6F, 0.8F + 0.1F * blows(progress / (float) time));
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, geode.copyWithCount(1)), worldPosition.getX() + 0.5, worldPosition.getY() + 1.15, worldPosition.getZ() + 0.5, 8, 0.15, 0.1, 0.15, 0.04);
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

    /** From its first picture, whenever it starts to work. */
    @Override
    public float ticks(float partialTick) {
        return level == null ? 0 : level.getGameTime() - since + partialTick;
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
        boolean now = tag.getBoolean("Working");
        if (now && !working && level != null) since = level.getGameTime();
        working = now;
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
