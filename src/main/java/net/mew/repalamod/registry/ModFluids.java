package net.mew.repalamod.registry;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.alchemy.Sap;
import net.mew.repalamod.content.fluid.ModFluidType;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import org.joml.Vector3f;

import java.util.EnumMap;
import java.util.Map;

public final class ModFluids {
    public static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, RepalamodMod.MODID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(ForgeRegistries.FLUIDS, RepalamodMod.MODID);

    public static final RegistryObject<FluidType> ANGELIC_WATER_TYPE = FLUID_TYPES.register("angelic_water",
            () -> new ModFluidType("angelic_water_still", "angelic_water_flow", new Vector3f(0.0F, 0.8F, 0.8F)));
    public static final RegistryObject<FluidType> SULFURIC_WATER_TYPE = FLUID_TYPES.register("sulfuric_water",
            () -> new ModFluidType("sulfuricstill", "sulfuric_flowing", null));

    public static final RegistryObject<FlowingFluid> ANGELIC_WATER = FLUIDS.register("angelic_water",
            () -> new ForgeFlowingFluid.Source(angelicWater()));
    public static final RegistryObject<FlowingFluid> FLOWING_ANGELIC_WATER = FLUIDS.register("flowing_angelic_water",
            () -> new ForgeFlowingFluid.Flowing(angelicWater()));
    public static final RegistryObject<FlowingFluid> SULFURIC_WATER = FLUIDS.register("sulfuric_water",
            () -> new ForgeFlowingFluid.Source(sulfuricWater()) {
                @Override
                public ParticleOptions getDripParticle() {
                    return ParticleTypes.DRIPPING_WATER;
                }
            });
    public static final RegistryObject<FlowingFluid> FLOWING_SULFURIC_WATER = FLUIDS.register("flowing_sulfuric_water",
            () -> new ForgeFlowingFluid.Flowing(sulfuricWater()) {
                @Override
                public ParticleOptions getDripParticle() {
                    return ParticleTypes.DRIPPING_WATER;
                }
            });

    /** The saps only flow into flasks and tanks: they have no block and no bucket. */
    public static final Map<Sap, RegistryObject<Fluid>> SAPS = new EnumMap<>(Sap.class);

    static {
        for (Sap sap : Sap.values()) {
            if (sap == Sap.WATER_BIRCH) continue;
            String id = sap.getSerializedName() + "_sap";
            RegistryObject<FluidType> type = FLUID_TYPES.register(id, () -> new ModFluidType(sap.color));
            SAPS.put(sap, FLUIDS.register(id, () -> new ForgeFlowingFluid.Source(new ForgeFlowingFluid.Properties(type, sap::fluid, sap::fluid))));
        }
    }

    private ModFluids() {}

    private static ForgeFlowingFluid.Properties angelicWater() {
        return new ForgeFlowingFluid.Properties(ANGELIC_WATER_TYPE, ANGELIC_WATER, FLOWING_ANGELIC_WATER)
                .explosionResistance(100.0F).bucket(ModItems.ANGELIC_WATER_BUCKET).block(() -> (LiquidBlock) ModBlocks.ANGELIC_WATER.get());
    }

    private static ForgeFlowingFluid.Properties sulfuricWater() {
        return new ForgeFlowingFluid.Properties(SULFURIC_WATER_TYPE, SULFURIC_WATER, FLOWING_SULFURIC_WATER)
                .explosionResistance(100.0F).bucket(ModItems.SULFURIC_WATER_BUCKET).block(() -> (LiquidBlock) ModBlocks.SULFURIC_WATER.get());
    }
}
