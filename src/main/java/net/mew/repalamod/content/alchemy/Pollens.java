package net.mew.repalamod.content.alchemy;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.job.JobEvents;
import net.mew.repalamod.content.job.JobSources;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/** What is thrown into a hot cauldron: the flower of an ore becomes its pollen, and the pollen becomes the metal. */
final class Pollens {
    private Pollens() {}

    static void collect(ServerLevel level, BlockPos pos, CauldronEntity cauldron) {
        // what comes out jumps up: it is not thrown in
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).expandTowards(0, 0.6D, 0).deflate(0.1D, 0, 0.1D), item -> !item.getTags().contains("repalamod_cauldron"));
        if (items.isEmpty() || !cauldron.formed() || !cauldron.heated() || !Profiles.of(level).is(Toggle.MACHINES)) return;
        for (ItemEntity thrown : items) {
            ItemStack stack = thrown.getItem();
            for (ItemStack ball; stack.is(ModItems.GLUEBALL_PATTERN.get()) && thrown.isAlive() && !(ball = cauldron.mould()).isEmpty(); stack = thrown.getItem()) {
                CauldronCrafts.use(thrown);
                out(level, pos, ball);
                bubble(level, pos, 1.0F);
            }
            if (of(stack.getItem(), level.random).isEmpty()) continue;
            boolean flower = !isPollen(stack.getItem());
            for (int i = 0; i < stack.getCount(); i++) out(level, pos, of(stack.getItem(), level.random));
            if (flower && thrown.getOwner() instanceof ServerPlayer player) JobEvents.pay(player, JobSources.find(JobSources.Way.POLLEN, null), stack.getCount());
            thrown.discard();
            bubble(level, pos, flower ? 1.4F : 0.8F);
        }
        for (ItemStack made; !(made = CauldronCrafts.make(items)).isEmpty(); ) {
            out(level, pos, made);
            bubble(level, pos, 1.2F);
        }
    }

    private static void bubble(ServerLevel level, BlockPos pos, float pitch) {
        level.sendParticles(ParticleTypes.WITCH, pos.getX() + 0.5D, pos.getY() + 1.2D, pos.getZ() + 0.5D, 25, 0.3D, 0.2D, 0.3D, 0.1D);
        level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.8F, pitch);
    }

    private static void out(ServerLevel level, BlockPos pos, ItemStack stack) {
        ItemEntity item = new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 1.3D, pos.getZ() + 0.5D, stack, (level.random.nextDouble() - 0.5D) * 0.25D, 0.35D, (level.random.nextDouble() - 0.5D) * 0.25D);
        item.addTag("repalamod_cauldron");
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    private static boolean isPollen(Item item) {
        return item == ModItems.AMETHYST_POLLEN.get() || item == ModItems.TITANE_POLLEN.get() || item == ModItems.PALADIUM_POLLEN.get();
    }

    /** The amounts of metal are those of Paladium. */
    private static ItemStack of(Item item, RandomSource random) {
        if (item == ModBlocks.MINERAL_FLOWER.get().asItem()) return new ItemStack(random.nextBoolean() ? ModItems.AMETHYST_POLLEN.get() : ModItems.TITANE_POLLEN.get());
        if (item == ModBlocks.PALADIUM_FLOWER.get().asItem()) return new ItemStack(ModItems.PALADIUM_POLLEN.get());
        if (item == ModBlocks.ENDIUM_FLOWER.get().asItem()) return new ItemStack(ModItems.ENDIUM_POLLEN.get());
        if (item == ModItems.AMETHYST_POLLEN.get()) return new ItemStack(ForgeRegistries.ITEMS.getValue(RepalamodMod.id("amethyst_block")), 2);
        if (item == ModItems.TITANE_POLLEN.get()) return new ItemStack(ForgeRegistries.ITEMS.getValue(RepalamodMod.id("titane_block")));
        if (item == ModItems.PALADIUM_POLLEN.get()) return new ItemStack(ModItems.PALADIUM_INGOT.get(), 5);
        return ItemStack.EMPTY;
    }
}
