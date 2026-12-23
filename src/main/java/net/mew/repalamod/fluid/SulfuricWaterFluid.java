package net.mew.repalamod.fluid;

import net.minecraftforge.fluids.ForgeFlowingFluid;

import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.ParticleOptions;

import net.mew.repalamod.init.RepalamodModItems;
import net.mew.repalamod.init.RepalamodModFluids;
import net.mew.repalamod.init.RepalamodModFluidTypes;
import net.mew.repalamod.init.RepalamodModBlocks;

public abstract class SulfuricWaterFluid extends ForgeFlowingFluid {
	public static final ForgeFlowingFluid.Properties PROPERTIES = new ForgeFlowingFluid.Properties(() -> RepalamodModFluidTypes.SULFURIC_WATER_TYPE.get(), () -> RepalamodModFluids.SULFURIC_WATER.get(),
			() -> RepalamodModFluids.FLOWING_SULFURIC_WATER.get()).explosionResistance(100f).bucket(() -> RepalamodModItems.SULFURIC_WATER_BUCKET.get()).block(() -> (LiquidBlock) RepalamodModBlocks.SULFURIC_WATER.get());

	private SulfuricWaterFluid() {
		super(PROPERTIES);
	}

	@Override
	public ParticleOptions getDripParticle() {
		return ParticleTypes.DRIPPING_WATER;
	}

	public static class Source extends SulfuricWaterFluid {
		public int getAmount(FluidState state) {
			return 8;
		}

		public boolean isSource(FluidState state) {
			return true;
		}
	}

	public static class Flowing extends SulfuricWaterFluid {
		protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
			super.createFluidStateDefinition(builder);
			builder.add(LEVEL);
		}

		public int getAmount(FluidState state) {
			return state.getValue(LEVEL);
		}

		public boolean isSource(FluidState state) {
			return false;
		}
	}
}