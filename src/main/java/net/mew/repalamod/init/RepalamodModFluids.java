/*
 * MCreator note: This file will be REGENERATED on each build.
 */
package net.mew.repalamod.init;

import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.api.distmarker.Dist;

import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ItemBlockRenderTypes;

import net.mew.repalamod.fluid.SulfuricWaterFluid;
import net.mew.repalamod.fluid.AngelicWaterFluid;
import net.mew.repalamod.RepalamodMod;

public class RepalamodModFluids {
	public static final DeferredRegister<Fluid> REGISTRY = DeferredRegister.create(ForgeRegistries.FLUIDS, RepalamodMod.MODID);
	public static final RegistryObject<FlowingFluid> ANGELIC_WATER = REGISTRY.register("angelic_water", AngelicWaterFluid.Source::new);
	public static final RegistryObject<FlowingFluid> FLOWING_ANGELIC_WATER = REGISTRY.register("flowing_angelic_water", AngelicWaterFluid.Flowing::new);
	public static final RegistryObject<FlowingFluid> SULFURIC_WATER = REGISTRY.register("sulfuric_water", SulfuricWaterFluid.Source::new);
	public static final RegistryObject<FlowingFluid> FLOWING_SULFURIC_WATER = REGISTRY.register("flowing_sulfuric_water", SulfuricWaterFluid.Flowing::new);

	@Mod.EventBusSubscriber(bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
	public static class FluidsClientSideHandler {
		@SubscribeEvent
		public static void clientSetup(FMLClientSetupEvent event) {
			ItemBlockRenderTypes.setRenderLayer(ANGELIC_WATER.get(), RenderType.translucent());
			ItemBlockRenderTypes.setRenderLayer(FLOWING_ANGELIC_WATER.get(), RenderType.translucent());
			ItemBlockRenderTypes.setRenderLayer(SULFURIC_WATER.get(), RenderType.translucent());
			ItemBlockRenderTypes.setRenderLayer(FLOWING_SULFURIC_WATER.get(), RenderType.translucent());
		}
	}
}