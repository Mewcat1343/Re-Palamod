package net.mew.repalamod.content.corruption;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Where the corruption comes from, and what it makes of the land. It remembers the block it took, to give it back. */
public class CorruptedBlock extends Block {
    /** The most common blocks, which the state alone remembers. All the others are kept by {@link CorruptedMemory}. */
    public enum Origin implements StringRepresentable {
        NONE(Blocks.AIR), GRASS(Blocks.GRASS_BLOCK), DIRT(Blocks.DIRT), COARSE_DIRT(Blocks.COARSE_DIRT), PODZOL(Blocks.PODZOL), MYCELIUM(Blocks.MYCELIUM), MUD(Blocks.MUD), CLAY(Blocks.CLAY), MOSS(Blocks.MOSS_BLOCK),
        STONE(Blocks.STONE), DEEPSLATE(Blocks.DEEPSLATE), GRANITE(Blocks.GRANITE), DIORITE(Blocks.DIORITE), ANDESITE(Blocks.ANDESITE), TUFF(Blocks.TUFF), CALCITE(Blocks.CALCITE),
        SAND(Blocks.SAND), RED_SAND(Blocks.RED_SAND), SANDSTONE(Blocks.SANDSTONE), RED_SANDSTONE(Blocks.RED_SANDSTONE), GRAVEL(Blocks.GRAVEL), TERRACOTTA(Blocks.TERRACOTTA),
        SNOW(Blocks.SNOW_BLOCK), ICE(Blocks.ICE), PACKED_ICE(Blocks.PACKED_ICE),
        OAK_LOG(Blocks.OAK_LOG), SPRUCE_LOG(Blocks.SPRUCE_LOG), BIRCH_LOG(Blocks.BIRCH_LOG), JUNGLE_LOG(Blocks.JUNGLE_LOG), ACACIA_LOG(Blocks.ACACIA_LOG), DARK_OAK_LOG(Blocks.DARK_OAK_LOG), MANGROVE_LOG(Blocks.MANGROVE_LOG), CHERRY_LOG(Blocks.CHERRY_LOG),
        OAK_LEAVES(Blocks.OAK_LEAVES), SPRUCE_LEAVES(Blocks.SPRUCE_LEAVES), BIRCH_LEAVES(Blocks.BIRCH_LEAVES), JUNGLE_LEAVES(Blocks.JUNGLE_LEAVES), ACACIA_LEAVES(Blocks.ACACIA_LEAVES), DARK_OAK_LEAVES(Blocks.DARK_OAK_LEAVES), MANGROVE_LEAVES(Blocks.MANGROVE_LEAVES), CHERRY_LEAVES(Blocks.CHERRY_LEAVES);

        private static final Map<Block, Origin> BY_BLOCK = new HashMap<>();
        private final Block block;

        static {
            for (Origin origin : values()) if (origin != NONE) BY_BLOCK.put(origin.block, origin);
        }

        Origin(Block block) {
            this.block = block;
        }

        /** NONE for what this list does not give back exactly as it was. */
        static Origin of(BlockState state) {
            Origin origin = BY_BLOCK.getOrDefault(state.getBlock(), NONE);
            return origin.healed() == state ? origin : NONE;
        }

        BlockState healed() {
            BlockState state = block.defaultBlockState();
            return state.hasProperty(LeavesBlock.DISTANCE) ? state.setValue(LeavesBlock.DISTANCE, 1) : state;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Origin> ORIGIN = EnumProperty.create("origin", Origin.class);

    public CorruptedBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ORIGIN, Origin.NONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ORIGIN);
    }

    /** One block is enough to begin, and even to wake the event up if it is left there. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level instanceof ServerLevel server && placer instanceof Player && server.dimension() == Level.OVERWORLD) CorruptedZones.of(server).sow(pos);
    }

    /** Broken by someone, and not healed: what it was is lost. */
    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!moved && !now.is(this) && level instanceof ServerLevel server) CorruptedMemory.of(server.getChunkAt(pos)).take(pos);
        super.onRemove(state, level, pos, now, moved);
    }
}
