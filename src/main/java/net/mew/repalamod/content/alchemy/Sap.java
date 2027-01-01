package net.mew.repalamod.content.alchemy;

import net.mew.repalamod.material.WoodSet;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModFluids;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/** The violet sap of the trees of Paladium, a little different from one to the next. The water birch only holds water, dead wood has none left. */
public enum Sap implements StringRepresentable {
    OSTRYA("ostrya", () -> ModBlocks.OSTRYA, 0x55C434),
    MAPLE("maple", () -> ModBlocks.MAPLE, 0xC43A50),
    JACARANDA("jacaranda", () -> ModBlocks.JACARANDA, 0x3ABFAE),
    JUDEECERCIS("judeecercis", () -> ModBlocks.JUDEECERCIS, 0xC49B36),
    WATER_BIRCH("water_birch", () -> ModBlocks.WATER_BIRCH, 0x4A7FE0);

    private static final int VIOLET = 0x8A3FC8;

    private final String name;
    private final Supplier<WoodSet> wood;
    public final int color;

    Sap(String name, Supplier<WoodSet> wood, int hue) {
        this.name = name;
        this.wood = wood;
        int mixed = 0;
        for (int shift = 0; shift <= 16; shift += 8) mixed |= Math.round((VIOLET >> shift & 255) * 0.72F + (hue >> shift & 255) * 0.28F) << shift;
        color = mixed;
    }

    public WoodSet wood() {
        return wood.get();
    }

    public Fluid fluid() {
        return this == WATER_BIRCH ? Fluids.WATER : ModFluids.SAPS.get(this).get();
    }

    /** What a tap would draw from this block. */
    @Nullable
    public static Sap of(BlockState state) {
        if (state.is(ModBlocks.TAPPED_LOG.get())) return state.getValue(TappedLogBlock.WOOD);
        for (Sap sap : values()) if (state.is(sap.wood().log().get())) return sap;
        return null;
    }

    @Nullable
    public static Sap of(Fluid fluid) {
        for (Sap sap : values()) if (sap != WATER_BIRCH && fluid.isSame(sap.fluid())) return sap;
        return null;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
