/*
 * MCreator note: This file will be REGENERATED on each build.
 */
package net.mew.repalamod.init;

import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.fluids.FluidType;

import net.mew.repalamod.fluid.types.SulfuricWaterFluidType;
import net.mew.repalamod.fluid.types.AngelicWaterFluidType;
import net.mew.repalamod.RepalamodMod;

public class RepalamodModFluidTypes {
	public static final DeferredRegister<FluidType> REGISTRY = DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, RepalamodMod.MODID);
	public static final RegistryObject<FluidType> ANGELIC_WATER_TYPE = REGISTRY.register("angelic_water", AngelicWaterFluidType::new);
	public static final RegistryObject<FluidType> SULFURIC_WATER_TYPE = REGISTRY.register("sulfuric_water", SulfuricWaterFluidType::new);
}