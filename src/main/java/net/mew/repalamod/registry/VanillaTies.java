package net.mew.repalamod.registry;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.arrow.ModArrowEntity;
import net.mew.repalamod.content.arrow.ModArrowItem;
import net.mew.repalamod.content.block.ModCropBlock;
import net.mew.repalamod.content.explosive.DynamiteEntity;
import net.mew.repalamod.content.explosive.DynamiteItem;
import net.mew.repalamod.profile.Profile;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.Util;
import net.minecraft.core.BlockSource;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.AbstractProjectileDispenseBehavior;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.DispenseFluidContainer;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.RegistryObject;

/** What the blocks of the game do with those of the mod: fire, compost, flower pots and dispensers. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class VanillaTies {
    private VanillaTies() {}

    @SubscribeEvent
    public static void onSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            for (RegistryObject<Block> block : ModBlocks.BLOCKS.getEntries()) burn(block.get());
            for (RegistryObject<Item> item : ModBlocks.BLOCK_ITEMS.getEntries()) compost(item.get());
            for (RegistryObject<Item> item : ModItems.ITEMS.getEntries()) {
                compost(item.get());
                dispense(item.get());
            }
            ModBlocks.POTTED.forEach((plant, pot) -> ((FlowerPotBlock) Blocks.FLOWER_POT).addPlant(plant.getId(), pot));
        });
    }

    /** The wood that lava lights spreads the fire as well, as fast as that of the game. */
    private static void burn(Block block) {
        if (!block.defaultBlockState().ignitedByLava()) return;
        FireBlock fire = (FireBlock) Blocks.FIRE;
        if (block instanceof LeavesBlock) fire.setFlammable(block, 30, 60);
        else fire.setFlammable(block, 5, block instanceof RotatedPillarBlock ? 5 : 20);
    }

    private static void compost(Item item) {
        if (!(item instanceof BlockItem placer)) return;
        Block block = placer.getBlock();
        if (block instanceof LeavesBlock || block instanceof SaplingBlock || block instanceof ModCropBlock) ComposterBlock.COMPOSTABLES.putIfAbsent(item, 0.3F);
        else if (block instanceof BushBlock) ComposterBlock.COMPOSTABLES.putIfAbsent(item, 0.65F);
    }

    private static void dispense(Item item) {
        if (item instanceof BucketItem) DispenserBlock.registerBehavior(item, DispenseFluidContainer.getInstance());
        if (item instanceof ModArrowItem) DispenserBlock.registerBehavior(item, new AbstractProjectileDispenseBehavior() {
            @Override
            protected Projectile getProjectile(Level level, Position place, ItemStack stack) {
                ModArrowEntity arrow = new ModArrowEntity(level, place, stack);
                arrow.pickup = AbstractArrow.Pickup.ALLOWED;
                return arrow;
            }
        });
        if (item instanceof DynamiteItem) DispenserBlock.registerBehavior(item, new AbstractProjectileDispenseBehavior() {
            private final DefaultDispenseItemBehavior drop = new DefaultDispenseItemBehavior();

            /** Where the profile of the world forbids them, they fall out like any item. */
            @Override
            public ItemStack execute(BlockSource source, ItemStack stack) {
                Profile profile = Profiles.of(source.getLevel());
                boolean allowed = profile.is(Toggle.DYNAMITE) && (!stack.is(ModItems.ENDIUM_DYNAMITE.get()) || profile.is(Toggle.ENDIUM_DYNAMITE));
                return allowed ? super.execute(source, stack) : drop.dispense(source, stack);
            }

            @Override
            protected Projectile getProjectile(Level level, Position place, ItemStack stack) {
                return Util.make(new DynamiteEntity(ModEntities.DYNAMITE.get(), level), dynamite -> {
                    dynamite.setPos(place.x(), place.y(), place.z());
                    dynamite.setItem(stack.copyWithCount(1));
                });
            }
        });
    }
}
