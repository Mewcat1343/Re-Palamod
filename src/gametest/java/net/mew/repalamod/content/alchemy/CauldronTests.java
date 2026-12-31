package net.mew.repalamod.content.alchemy;

import net.mew.repalamod.content.machine.TankBlockEntity;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** The alchemy cauldron: what it needs, what it gives, what it keeps. */
@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class CauldronTests {
    @GameTest(template = "empty")
    public static void theCauldronFillsThreeBottles(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos core = helper.absolutePos(new BlockPos(4, 3, 4));
        level.setBlockAndUpdate(core, ModBlocks.CAULDRON_CORE.get().defaultBlockState());
        CauldronEntity cauldron = (CauldronEntity) level.getBlockEntity(core);
        check("casing".equals(cauldron.missing()), "casings first");
        for (Direction side : Direction.Plane.HORIZONTAL) level.setBlockAndUpdate(core.relative(side), ModBlocks.CAULDRON_CASING.get().defaultBlockState());
        check("tank".equals(cauldron.missing()), "then a tank");
        level.setBlockAndUpdate(core.north().above(), ModBlocks.AMETHYST_TANK.get().defaultBlockState());
        TankBlockEntity tank = (TankBlockEntity) level.getBlockEntity(core.north().above());
        tank.tank().fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);
        check("heat".equals(cauldron.missing()), "then heat");
        level.setBlockAndUpdate(core.below(), Blocks.MAGMA_BLOCK.defaultBlockState());
        check("flowers".equals(cauldron.missing()) && cauldron.fill().isEmpty(), "then flowers");

        check(!cauldron.add(new ItemStack(Items.POPPY)), "a poppy has no essence");
        check(cauldron.add(new ItemStack(ModBlocks.SAUGE.get())) && cauldron.add(new ItemStack(ModBlocks.SAUGE.get())) && cauldron.add(new ItemStack(ModBlocks.MINT_FLOWER.get())), "three flowers");
        check(!cauldron.add(new ItemStack(ModBlocks.SAUGE.get())), "a fourth one");
        check(cauldron.takeBack().is(ModBlocks.MINT_FLOWER.get().asItem()) && cauldron.add(new ItemStack(ModBlocks.MINT_FLOWER.get())), "taken back");

        ItemStack elixir = cauldron.fill();
        List<MobEffectInstance> effects = PotionUtils.getMobEffects(elixir);
        check(elixir.is(Items.POTION) && effects.size() == 2, "two effects");
        check(effects.stream().anyMatch(effect -> effect.getEffect() == MobEffects.DAMAGE_BOOST && effect.getAmplifier() == 1), "sage twice is strength II");
        check(cauldron.takeBack().isEmpty() && cauldron.spill().isEmpty(), "boiled flowers stay in");
        CompoundTag saved = cauldron.saveWithoutMetadata();
        cauldron.load(saved);
        check(cauldron.left() == 2, "left after a save: " + cauldron.left());
        check(!cauldron.fill().isEmpty() && !cauldron.fill().isEmpty() && cauldron.fill().isEmpty(), "exactly three bottles");
        check(tank.tank().getFluidAmount() == 250, "water left " + tank.tank().getFluidAmount());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theLiquidChangesTheElixir(GameTestHelper helper) {
        List<ItemStack> mint = List.of(new ItemStack(ModBlocks.MINT_FLOWER.get()));
        check(Alchemy.Base.of(ModFluids.ANGELIC_WATER.get()) == Alchemy.Base.ANGELIC && Alchemy.Base.of(ModFluids.SULFURIC_WATER.get()) == Alchemy.Base.SULFURIC && Alchemy.Base.of(Fluids.LAVA) == null, "liquids");
        int plain = PotionUtils.getMobEffects(Alchemy.brew(mint, Alchemy.Base.WATER)).get(0).getDuration();
        check(PotionUtils.getMobEffects(Alchemy.brew(mint, Alchemy.Base.ANGELIC)).get(0).getDuration() == 2 * plain, "angelic lasts twice as long");
        check(Alchemy.brew(mint, Alchemy.Base.SULFURIC).is(Items.SPLASH_POTION), "sulfuric is thrown");
        helper.succeed();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
