package net.mew.repalamod.worldgen;

import net.mew.repalamod.RepalamodMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/** The tree of a wood, sometimes its shiny form. */
public class WoodTreeGrower extends AbstractTreeGrower {
    private static final float SHINY_CHANCE = 0.07F;
    private final String tree;
    private final boolean shiny;

    public WoodTreeGrower(String tree, boolean shiny) {
        this.tree = tree;
        this.shiny = shiny;
    }

    @Override
    protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredFeature(RandomSource random, boolean hasFlower) {
        String name = shiny && random.nextFloat() < SHINY_CHANCE ? "shiny_" + tree : tree;
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, RepalamodMod.id(name));
    }
}
