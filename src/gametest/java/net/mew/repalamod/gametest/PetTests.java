package net.mew.repalamod.gametest;

import net.mew.repalamod.content.pet.PetEntity;
import net.mew.repalamod.content.pet.PetSpecies;
import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class PetTests {
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);

    @GameTest(template = "empty")
    public static void snailIsTamedRaisedAndSaved(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        PetEntity snail = helper.spawnWithNoFreeWill(ModEntities.SNAIL.get(), CENTER);
        snail.setSpecies(PetSpecies.TITANE_SNAIL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.BIG_PET_XP.get()));
        snail.mobInteract(player, InteractionHand.MAIN_HAND);
        check(!snail.isTame() && snail.petLevel() == 1, "raised while wild");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PET_SNACK.get()));
        snail.mobInteract(player, InteractionHand.MAIN_HAND);
        check(player.getUUID().equals(snail.getOwnerUUID()) && player.getMainHandItem().isEmpty(), "not tamed");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.BIG_PET_XP.get()));
        snail.mobInteract(player, InteractionHand.MAIN_HAND);
        check(snail.petLevel() == 4 && snail.getMaxHealth() == 19.0F, "level " + snail.petLevel() + ", health " + snail.getMaxHealth());
        CompoundTag saved = new CompoundTag();
        snail.saveWithoutId(saved);
        PetEntity copy = ModEntities.SNAIL.get().create(helper.getLevel());
        copy.load(saved);
        check(copy.species() == PetSpecies.TITANE_SNAIL && copy.petLevel() == 4 && copy.getHealth() == snail.getHealth(), "saved " + copy.species() + copy.petLevel());
        done(helper);
    }

    @GameTest(template = "empty")
    public static void wildSnailLeavesItsShell(GameTestHelper helper) {
        PetEntity snail = helper.spawnWithNoFreeWill(ModEntities.SNAIL.get(), CENTER);
        snail.setSpecies(PetSpecies.PALADIUM_SNAIL);
        snail.kill();
        check(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(CENTER)).inflate(3)).stream().anyMatch(item -> item.getItem().is(ModItems.PALADIUM_SNAIL_SHELL.get())), "no shell");
        done(helper);
    }

    @GameTest(template = "empty")
    public static void crabHatchesTamed(GameTestHelper helper) {
        helper.setBlock(CENTER.below(), Blocks.SAND);
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack egg = new ItemStack(ModItems.CRAB_EGG.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, egg);
        BlockPos ground = helper.absolutePos(CENTER.below());
        egg.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(ground), Direction.UP, ground, false)));
        var crabs = helper.getLevel().getEntitiesOfClass(PetEntity.class, new AABB(ground).inflate(2));
        check(crabs.size() == 1 && player.getUUID().equals(crabs.get(0).getOwnerUUID()) && crabs.get(0).species() == PetSpecies.CRAB && egg.isEmpty(), crabs.size() + " crabs");
        done(helper);
    }

    private static void done(GameTestHelper helper) {
        helper.killAllEntities();
        helper.succeed();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
