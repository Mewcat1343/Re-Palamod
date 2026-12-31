package net.mew.repalamod.material;

import net.mew.repalamod.content.block.ModStairBlock;
import net.mew.repalamod.content.block.StrippableBlock;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.RegistryObject;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** Every block made from one kind of tree. {@code leaves}, {@code shinyLog} and {@code shinyWood} do not exist for all of them. */
public record WoodSet(String name,
                      RegistryObject<Block> log, RegistryObject<Block> wood,
                      RegistryObject<Block> strippedLog, RegistryObject<Block> strippedWood,
                      RegistryObject<Block> planks, @Nullable RegistryObject<Block> leaves,
                      RegistryObject<Block> stairs, RegistryObject<Block> slab,
                      RegistryObject<Block> fence, RegistryObject<Block> fenceGate,
                      RegistryObject<Block> pressurePlate, RegistryObject<Block> button,
                      @Nullable RegistryObject<Block> shinyLog, @Nullable RegistryObject<Block> shinyWood) {
    private static final List<WoodSet> SETS = new ArrayList<>();

    public static List<WoodSet> all() {
        return Collections.unmodifiableList(SETS);
    }

    /** Everything that counts as a log: logs, wood blocks, stripped or not, and the shiny ones. */
    public List<RegistryObject<Block>> logs() {
        return Stream.of(log, wood, strippedLog, strippedWood, shinyLog, shinyWood).filter(Objects::nonNull).toList();
    }

    public static Builder wood(String name) {
        return new Builder(name);
    }

    /** By default: as quick to break as the wood of the game, common, no leaves, no shiny logs. */
    public static final class Builder {
        private final String name;
        private Rarity rarity = Rarity.COMMON;
        private SoundType sound = SoundType.WOOD;
        private float[] trunk = {2, 3};
        private float[] stripped = {2, 3};
        private float[] planks = {2, 3};
        private float[] crafted = {2, 3};
        private float[] leaves;
        private boolean shiny;

        private Builder(String name) {
            this.name = name;
        }

        /** Rarity of the trunk, planks and leaves. */
        public Builder rarity(Rarity rarity) {
            this.rarity = rarity;
            return this;
        }

        public Builder sound(SoundType sound) {
            this.sound = sound;
            return this;
        }

        public Builder trunk(float hardness, float resistance) {
            trunk = new float[] {hardness, resistance};
            return this;
        }

        public Builder stripped(float hardness, float resistance) {
            stripped = new float[] {hardness, resistance};
            return this;
        }

        public Builder planks(float hardness, float resistance) {
            planks = new float[] {hardness, resistance};
            return this;
        }

        /** Stairs, slab, fence, gate, pressure plate and button. */
        public Builder crafted(float hardness, float resistance) {
            crafted = new float[] {hardness, resistance};
            return this;
        }

        public Builder leaves(float hardness, float resistance) {
            leaves = new float[] {hardness, resistance};
            return this;
        }

        public Builder shiny() {
            shiny = true;
            return this;
        }

        public WoodSet register() {
            RegistryObject<Block> strippedLog = ModBlocks.register("stripped_" + name + "_log", rarity, () -> new RotatedPillarBlock(properties(stripped)));
            RegistryObject<Block> strippedWood = ModBlocks.register("stripped_" + name + "_wood", rarity, () -> new RotatedPillarBlock(properties(stripped)));
            RegistryObject<Block> planksBlock = ModBlocks.register(name + "_planks", rarity, () -> new Block(properties(planks)));
            WoodSet set = new WoodSet(name,
                    ModBlocks.register(name + "_log", rarity, () -> new StrippableBlock(strippedLog, properties(trunk))),
                    ModBlocks.register(name + "_wood", rarity, () -> new StrippableBlock(strippedWood, properties(trunk))),
                    strippedLog, strippedWood, planksBlock,
                    leaves == null ? null : ModBlocks.register(name + "_leaves", rarity, () -> new LeavesBlock(leaves())),
                    crafted("stairs", () -> new ModStairBlock(planksBlock, properties(crafted))),
                    crafted("slab", () -> new SlabBlock(properties(crafted))),
                    crafted("fence", () -> new FenceBlock(openShape().forceSolidOn())),
                    crafted("fencegate", () -> new FenceGateBlock(openShape().forceSolidOn(), WoodType.OAK)),
                    crafted("pressure_plate", () -> new PressurePlateBlock(PressurePlateBlock.Sensitivity.EVERYTHING,
                            small().forceSolidOn(), BlockSetType.OAK)),
                    crafted("button", () -> new ButtonBlock(small(), BlockSetType.OAK, 30, true)),
                    shiny ? shiny("log") : null,
                    shiny ? shiny("wood") : null);
            SETS.add(set);
            return set;
        }

        private RegistryObject<Block> crafted(String shape, Supplier<Block> block) {
            return ModBlocks.register(name + "_" + shape, Rarity.COMMON, block);
        }

        private RegistryObject<Block> shiny(String shape) {
            return ModBlocks.register("shiny_" + name + "_" + shape, Rarity.UNCOMMON, () -> new RotatedPillarBlock(properties(new float[] {2, 2})));
        }

        private BlockBehaviour.Properties properties(float[] strength) {
            return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).instrument(NoteBlockInstrument.BASS)
                    .sound(sound).strength(strength[0], strength[1]).ignitedByLava();
        }

        private BlockBehaviour.Properties openShape() {
            return properties(crafted).noOcclusion().isRedstoneConductor((state, level, pos) -> false);
        }

        private BlockBehaviour.Properties small() {
            return properties(crafted).noCollission().pushReaction(PushReaction.DESTROY).isRedstoneConductor((state, level, pos) -> false);
        }

        private BlockBehaviour.Properties leaves() {
            return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).sound(SoundType.GRASS).strength(leaves[0], leaves[1])
                    .noOcclusion().ignitedByLava().pushReaction(PushReaction.DESTROY)
                    .isRedstoneConductor((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false);
        }
    }
}
