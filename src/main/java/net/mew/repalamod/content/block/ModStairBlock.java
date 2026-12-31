package net.mew.repalamod.content.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;

import java.util.function.Supplier;

/** Vanilla stairs take the blast resistance of their base block. These keep the one of their own properties. */
public class ModStairBlock extends StairBlock {
    public ModStairBlock(Supplier<? extends Block> base, Properties properties) {
        super(() -> base.get().defaultBlockState(), properties);
    }

    @Override
    public float getExplosionResistance() {
        return explosionResistance;
    }
}
