package net.mew.repalamod.content.totem;

import net.mew.repalamod.content.block.ModCropBlock;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Burns paladium to make the crops around it grow. The size of its field, its pace and what an ingot is worth are those
 * of Paladium; that the crops of the mod grow twice as fast on fertile soil is a choice of this mod.
 */
public class FertilityTotemEntity extends BlockEntity {
    public static final int REACH = 7, FUEL = 64, PACE = 200, PLANTS = 2048;
    private int fuel, plants;

    public FertilityTotemEntity(BlockPos pos, BlockState state) {
        super(MachineRegistry.FERTILITY_TOTEM.get(), pos, state);
    }

    public int fuel() {
        return fuel;
    }

    /** How much of the ingot that burns is left, in percent. */
    public int left() {
        return fuel == 0 ? 0 : 100 - plants * 100 / PLANTS;
    }

    /** How many ingots go in. */
    public int feed(int ingots) {
        int taken = Math.min(ingots, FUEL - fuel);
        fuel += taken;
        setChanged();
        return taken;
    }

    void tick(ServerLevel level) {
        if (fuel > 0 && (level.getGameTime() + worldPosition.asLong()) % PACE == 0) grow(level);
    }

    /** One turn: every plant of the field gets one or two steps. */
    public void grow(ServerLevel level) {
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-REACH, 0, -REACH), worldPosition.offset(REACH, 0, REACH))) {
            if (fuel == 0) break;
            if (!help(level, pos.immutable()) || ++plants < PLANTS) continue;
            plants = 0;
            fuel--;
        }
        setChanged();
    }

    private static boolean help(ServerLevel level, BlockPos pos) {
        BlockState plant = level.getBlockState(pos);
        int steps = 1 + level.random.nextInt(2);
        if (plant.getBlock() instanceof CropBlock crop) {
            if (crop.isMaxAge(plant)) return false;
            if (crop instanceof ModCropBlock && level.getBlockState(pos.below()).is(ModBlocks.FERTILE_SOIL.get())) steps *= 2;
            level.setBlock(pos, crop.getStateForAge(Math.min(crop.getMaxAge(), crop.getAge(plant) + steps)), 2);
        } else if (plant.getBlock() instanceof SugarCaneBlock || plant.getBlock() instanceof BushBlock && plant.isRandomlyTicking()) {
            if (plant.getBlock() instanceof BonemealableBlock growing && !growing.isValidBonemealTarget(level, pos, plant, false)) return false;
            for (int i = 0; i < steps; i++) if (level.getBlockState(pos).is(plant.getBlock())) level.getBlockState(pos).randomTick(level, pos, level.random);
        } else {
            return false;
        }
        level.levelEvent(LevelEvent.PARTICLES_PLANT_GROWTH, pos, 0);
        return true;
    }

    /** Draws the edges of the field. */
    void show(ServerLevel level) {
        for (int i = -REACH; i <= REACH; i++) for (int side = -1; side <= 1; side += 2) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, worldPosition.getX() + 0.5 + i, worldPosition.getY() + 0.3, worldPosition.getZ() + 0.5 + side * REACH, 3, 0.2, 0.1, 0.2, 0);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, worldPosition.getX() + 0.5 + side * REACH, worldPosition.getY() + 0.3, worldPosition.getZ() + 0.5 + i, 3, 0.2, 0.1, 0.2, 0);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Fuel", fuel);
        tag.putInt("Plants", plants);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        fuel = tag.getInt("Fuel");
        plants = tag.getInt("Plants");
    }
}
