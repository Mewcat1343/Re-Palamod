package net.mew.repalamod.fluid;

import net.minecraftforge.fluids.ForgeFlowingFluid;

import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.LiquidBlock;

import net.mew.repalamod.init.RepalamodModItems;
import net.mew.repalamod.init.RepalamodModFluids;
import net.mew.repalamod.init.RepalamodModFluidTypes;
import net.mew.repalamod.init.RepalamodModBlocks;

public abstract class AngelicWaterFluid extends ForgeFlowingFluid {
	public static final ForgeFlowingFluid.Properties PROPERTIES = new ForgeFlowingFluid.Properties(() -> RepalamodModFluidTypes.ANGELIC_WATER_TYPE.get(), () -> RepalamodModFluids.ANGELIC_WATER.get(),
			() -> RepalamodModFluids.FLOWING_ANGELIC_WATER.get()).explosionResistance(100f).bucket(() -> RepalamodModItems.ANGELIC_WATER_BUCKET.get()).block(() -> (LiquidBlock) RepalamodModBlocks.ANGELIC_WATER.get());

	private AngelicWaterFluid() {
		super(PROPERTIES);
	}

	public static class Source extends AngelicWaterFluid {
		public int getAmount(FluidState state) {
			return 8;
		}

		public boolean isSource(FluidState state) {
			return true;
		}
	}

	public static class Flowing extends AngelicWaterFluid {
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