package net.mew.repalamod.content.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SpawnerBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

/** An empty spawner that can be crafted. A spawn egg chooses the creature; better metals work faster. */
public class MetalSpawnerBlock extends SpawnerBlock {
    private final int minDelay, maxDelay;

    public MetalSpawnerBlock(Properties properties, int minDelay, int maxDelay) {
        super(properties);
        this.minDelay = minDelay;
        this.maxDelay = maxDelay;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level instanceof ServerLevel) return (world, pos, blockState, entity) -> ((SpawnerBlockEntity) entity).getSpawner().serverTick((ServerLevel) world, pos);
        return (world, pos, blockState, entity) -> ((SpawnerBlockEntity) entity).getSpawner().clientTick(world, pos);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (!(held.getItem() instanceof SpawnEggItem egg) || !(level.getBlockEntity(pos) instanceof SpawnerBlockEntity spawner)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            choose(spawner, egg.getType(held.getTag()));
            level.sendBlockUpdated(pos, state, state, 3);
            if (!player.getAbilities().instabuild) held.shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public void choose(SpawnerBlockEntity spawner, EntityType<?> type) {
        CompoundTag creature = new CompoundTag();
        creature.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
        CompoundTag spawn = new CompoundTag();
        spawn.put("entity", creature);
        CompoundTag tag = spawner.saveWithoutMetadata();
        tag.put("SpawnData", spawn);
        tag.remove("SpawnPotentials");
        tag.putShort("Delay", (short) minDelay);
        tag.putShort("MinSpawnDelay", (short) minDelay);
        tag.putShort("MaxSpawnDelay", (short) maxDelay);
        spawner.load(tag);
        spawner.setChanged();
    }

    @Override
    public int getExpDrop(BlockState state, net.minecraft.world.level.LevelReader level, net.minecraft.util.RandomSource random, BlockPos pos, int fortune, int silkTouch) {
        return 0;
    }

    /** The vanilla spawner entity, allowed on our blocks. */
    public static class Entity extends SpawnerBlockEntity {
        public Entity(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        @Override
        public BlockEntityType<?> getType() {
            return net.mew.repalamod.content.machine.MachineRegistry.SPAWNER.get();
        }
    }
}
