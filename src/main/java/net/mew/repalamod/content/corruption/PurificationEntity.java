package net.mew.repalamod.content.corruption;

import net.mew.repalamod.content.machine.MachineBlockEntity;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

/** The purification table: the purifite put in it goes, one by one, against the nearest corrupted land. */
public class PurificationEntity extends MachineBlockEntity {
    public static final int SLOTS = 3, REACH = 96;
    /** Ticks for one purifite. */
    private static final int PACE = 10;
    /** What the screen shows: the size of the land, or -1, its purity, how the fight goes, its pace, and how far its edge is. */
    public static final int RADIUS = 0, PURITY = 1, FIGHT = 2, PULSE = 3, EDGE = 4, DATA = 5;
    private final ContainerData data = new SimpleContainerData(DATA);

    public PurificationEntity(BlockPos pos, BlockState state) {
        super(MachineRegistry.PURIFICATION_TABLE.get(), pos, state, SLOTS);
        data.set(RADIUS, -1);
    }

    /** What a purifite is worth, 0 for anything else. */
    public static int points(ItemStack stack) {
        return stack.is(ModItems.IMPERFECT_PURIFITE.get()) ? 4 : stack.is(ModItems.MEDIUM_PURIFITE.get()) ? 8 : stack.is(ModItems.AWESOME_PURIFITE.get()) ? 16
                : stack.is(ModItems.PERFECT_PURIFITE.get()) ? 32 : stack.is(ModItems.DIVINE_PURIFITE.get()) ? 64 : 0;
    }

    @Override
    public ContainerData data() {
        return data;
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        return points(stack) > 0;
    }

    @Override
    protected boolean isOutput(int slot) {
        return false;
    }

    @Override
    protected void serverTick(ServerLevel level) {
        if (level.getGameTime() % PACE != 0) return;
        CorruptedZones.Zone zone = level.dimension() == Level.OVERWORLD ? land(level) : null;
        data.set(RADIUS, zone == null ? -1 : zone.radius());
        if (zone == null) return;
        data.set(PURITY, zone.purity());
        data.set(FIGHT, zone.fight());
        data.set(PULSE, zone.pace().ordinal());
        data.set(EDGE, (int) Math.round(zone.depth(worldPosition.getX(), worldPosition.getZ())));
        for (int slot = 0; slot < SLOTS; slot++) {
            int points = points(items.getStackInSlot(slot));
            if (points == 0 || zone.purity() + points > CorruptedZones.MOST_PURITY) continue;
            items.extractItem(slot, 1, false);
            zone.purify(points);
            CorruptedZones.of(level).setDirty();
            level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 1.2F);
            level.sendParticles(ParticleTypes.END_ROD, worldPosition.getX() + 0.5, worldPosition.getY() + 1.2, worldPosition.getZ() + 0.5, 6, 0.2, 0.3, 0.2, 0.05);
            return;
        }
    }

    /** The nearest land. A corrupted block right under the table is one too, even if nothing made it spread yet. */
    @Nullable
    private CorruptedZones.Zone land(ServerLevel level) {
        CorruptedZones zones = CorruptedZones.of(level);
        BlockPos below = worldPosition.below();
        if (level.getBlockState(below).is(ModBlocks.CORRUPTED_BLOCK.get())) zones.sow(below);
        return zones.near(worldPosition.getX() + 0.5, worldPosition.getZ() + 0.5, REACH);
    }

    @Override
    protected void saveMachine(CompoundTag tag) {}

    @Override
    protected void loadMachine(CompoundTag tag) {}

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new PurificationMenu(id, inventory, this);
    }
}
