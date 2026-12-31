package net.mew.repalamod.content.block;

import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;

import java.util.function.Supplier;

/** Grows like wheat. Its fruit feeds the crusher. */
public class ModCropBlock extends CropBlock {
    private final Supplier<? extends ItemLike> seeds;

    public ModCropBlock(Properties properties, Supplier<? extends ItemLike> seeds) {
        super(properties);
        this.seeds = seeds;
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return seeds.get();
    }
}
