package net.mew.repalamod.material;

import net.mew.repalamod.content.block.ModStairBlock;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/** The storage block of a material, with its stairs and slab. */
public record MetalSet(String name, RegistryObject<Block> block, RegistryObject<Block> stairs, RegistryObject<Block> slab) {
    private static final List<MetalSet> SETS = new ArrayList<>();

    public static List<MetalSet> all() {
        return Collections.unmodifiableList(SETS);
    }

    public static MetalSet register(String name, Rarity rarity, Supplier<Block> storageBlock) {
        RegistryObject<Block> block = ModBlocks.register(name + "_block", rarity, storageBlock);
        MetalSet set = new MetalSet(name, block,
                ModBlocks.register(name + "_stairs", Rarity.COMMON, () -> new ModStairBlock(block, decorative())),
                ModBlocks.register(name + "_slab", Rarity.COMMON, () -> new SlabBlock(decorative())));
        SETS.add(set);
        return set;
    }

    private static BlockBehaviour.Properties decorative() {
        return BlockBehaviour.Properties.of().sound(SoundType.METAL).strength(1.0F, 10.0F);
    }
}
