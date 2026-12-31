package net.mew.repalamod.worldgen;

import com.mojang.serialization.Codec;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** One to three rich blocks hidden in the leaves of a wild shiny tree, against its trunk. Those grown from a sapling hide none. */
public class Treasure extends TreeDecorator {
    public static final DeferredRegister<TreeDecoratorType<?>> TYPES = DeferredRegister.create(Registries.TREE_DECORATOR_TYPE, RepalamodMod.MODID);
    private static final Treasure INSTANCE = new Treasure();
    public static final RegistryObject<TreeDecoratorType<Treasure>> TYPE = TYPES.register("treasure", () -> new TreeDecoratorType<>(Codec.unit(INSTANCE)));
    private static final int MOST = 3;

    /** Gold most of the time, findium one time out of four, a findium lucky block one time out of ten. */
    public static BlockState block(RandomSource random) {
        int draw = random.nextInt(100);
        return (draw < 10 ? ModBlocks.FINDIUM_LUCKY_BLOCK.get() : draw < 35 ? ModBlocks.FINDIUM_SET.block().get() : Blocks.GOLD_BLOCK).defaultBlockState();
    }

    public static int count(RandomSource random) {
        return 1 + random.nextInt(MOST);
    }

    @Override
    public void place(Context context) {
        Set<BlockPos> leaves = new HashSet<>(context.leaves());
        List<BlockPos> places = new ArrayList<>();
        for (BlockPos log : context.logs()) for (Direction side : Direction.Plane.HORIZONTAL) if (leaves.contains(log.relative(side))) places.add(log.relative(side));
        for (int left = count(context.random()); left > 0 && !places.isEmpty(); left--) context.setBlock(places.remove(context.random().nextInt(places.size())), block(context.random()));
    }

    @Override
    protected TreeDecoratorType<?> type() {
        return TYPE.get();
    }
}
