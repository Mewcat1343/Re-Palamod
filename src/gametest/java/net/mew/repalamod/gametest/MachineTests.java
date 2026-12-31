package net.mew.repalamod.gametest;

import net.mew.repalamod.content.block.ModCropBlock;
import net.mew.repalamod.content.chest.MetalChestBlock;
import net.mew.repalamod.content.chest.MetalChestBlockEntity;
import net.mew.repalamod.content.grinder.GrinderMetal;
import net.mew.repalamod.content.machine.CobblebreakerBlockEntity;
import net.mew.repalamod.content.machine.CrusherBlock;
import net.mew.repalamod.content.machine.CrusherBlockEntity;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.content.machine.PalamachineBlockEntity;
import net.mew.repalamod.content.machine.PalamachineRecipe;
import net.mew.repalamod.content.modifier.Modifier;
import net.mew.repalamod.content.modifier.Modifiers;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class MachineTests {
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);
    private static final RegistryObject<Item> PALADIUM_BLOCK = RegistryObject.create(new ResourceLocation("repalamod", "paladium_block"), ForgeRegistries.ITEMS);

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void palamachineJoinsInAnyOrderThenRepairs(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.PALAMACHINE.get());
        PalamachineBlockEntity machine = (PalamachineBlockEntity) helper.getBlockEntity(CENTER);
        put(machine, ModItems.PALADIUM_INGOT.get(), ModItems.PALADIUM_INGOT.get(), PALADIUM_BLOCK.get(), ModItems.PALADIUM_INGOT.get(), ModItems.PALADIUM_INGOT.get());
        helper.runAfterDelay(110, () -> {
            ItemStack ring = machine.items.extractItem(PalamachineBlockEntity.OUTPUT, 1, false);
            check(ring.is(ModItems.PALADIUM_SMALL_RING.get()), "joined: " + ring);
            check(machine.items.getStackInSlot(0).isEmpty(), "ingredients kept");
            ring.setDamageValue(100);
            ring.enchant(Enchantments.UNBREAKING, 3);
            put(machine, ModItems.PALADIUM_INGOT.get(), ModItems.PALADIUM_INGOT.get(), ModItems.PALADIUM_INGOT.get(), ModItems.PALADIUM_INGOT.get());
            machine.items.setStackInSlot(4, ring);
        });
        helper.runAfterDelay(225, () -> {
            ItemStack ring = machine.items.getStackInSlot(PalamachineBlockEntity.OUTPUT);
            check(ring.is(ModItems.PALADIUM_SMALL_RING.get()) && !ring.isDamaged() && !ring.isEnchanted(), "repaired: " + ring + ring.getTag());
            helper.setBlock(CENTER, Blocks.AIR);
            helper.succeed();
        });
    }

    /** The screen of each machine stays open in front of it, and closes once another block of the same kind took its place. */
    @GameTest(template = "empty")
    public static void screensBelongToTheirMachine(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        player.moveTo(Vec3.atCenterOf(helper.absolutePos(CENTER.above())));
        for (RegistryObject<Block> block : List.of(ModBlocks.GRINDER_BLOCK, ModBlocks.COBBLEBREAKER, ModBlocks.PALAMACHINE, ModBlocks.CRUSHER, ModBlocks.PALADIUM_FURNACE)) {
            helper.setBlock(CENTER, block.get());
            AbstractContainerMenu menu = ((MenuProvider) helper.getBlockEntity(CENTER)).createMenu(1, player.getInventory(), player);
            check(menu.stillValid(player), block.getId() + ": the screen closes at once");
            helper.setBlock(CENTER, Blocks.AIR);
            check(!menu.stillValid(player), block.getId() + ": the screen outlives its block");
            helper.setBlock(CENTER, block.get());
            check(!menu.stillValid(player), block.getId() + ": the screen moved to another block");
        }
        helper.setBlock(CENTER, Blocks.AIR);
        helper.succeed();
    }

    /** With the common particles full, the machine must stop, not draw again until a rare one comes. */
    @GameTest(template = "empty", timeoutTicks = 900)
    public static void fullCobblebreakerWaits(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.COBBLEBREAKER.get());
        CobblebreakerBlockEntity machine = (CobblebreakerBlockEntity) helper.getBlockEntity(CENTER);
        machine.items.setStackInSlot(CobblebreakerBlockEntity.INPUT, new ItemStack(Items.COBBLESTONE, 64));
        machine.items.setStackInSlot(CobblebreakerBlockEntity.UPGRADE, new ItemStack(ModItems.PALADIUM_COBBLEBREAKER_UPGRADE.get()));
        for (int i = 0; i < CobblebreakerBlockEntity.PARTICLES.size(); i++) {
            machine.items.setStackInSlot(CobblebreakerBlockEntity.FIRST_OUTPUT + i, new ItemStack(CobblebreakerBlockEntity.PARTICLES.get(i).get(), 64));
        }
        helper.runAfterDelay(400, () -> {
            int left = machine.items.getStackInSlot(CobblebreakerBlockEntity.INPUT).getCount();
            check(left > 30, "went on while full: " + left + " cobblestones left");
            for (int i = 0; i < CobblebreakerBlockEntity.PARTICLES.size(); i++) machine.items.setStackInSlot(CobblebreakerBlockEntity.FIRST_OUTPUT + i, ItemStack.EMPTY);
        });
        helper.runAfterDelay(850, () -> {
            int made = 0;
            for (int i = 0; i < CobblebreakerBlockEntity.PARTICLES.size(); i++) made += machine.items.getStackInSlot(CobblebreakerBlockEntity.FIRST_OUTPUT + i).getCount();
            check(made > 0 && machine.items.getStackInSlot(CobblebreakerBlockEntity.INPUT).isEmpty(), "did not start again: " + made);
            helper.setBlock(CENTER, Blocks.AIR);
            helper.killAllEntities();
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void palamachineStartsAgainWhenTheRecipeChanges(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.PALAMACHINE.get());
        PalamachineBlockEntity machine = (PalamachineBlockEntity) helper.getBlockEntity(CENTER);
        put(machine, PALADIUM_BLOCK.get(), ModItems.PALADIUM_INGOT.get(), ModItems.PALADIUM_INGOT.get(), ModItems.PALADIUM_INGOT.get(), ModItems.PALADIUM_INGOT.get());
        helper.runAfterDelay(80, () -> {
            check(machine.data().get(0) > 60, "progress " + machine.data().get(0));
            PalamachineRecipe other = (PalamachineRecipe) helper.getLevel().getRecipeManager().getAllRecipesFor(MachineRegistry.PALAMACHINE_RECIPE.get()).stream()
                    .filter(recipe -> recipe.getId().getPath().contains("unclaim_finder")).findFirst().orElseThrow();
            for (int i = 0; i < 5; i++) machine.items.setStackInSlot(i, other.ingredients().get(i).getItems()[0].copy());
        });
        helper.runAfterDelay(120, () -> {
            check(machine.items.getStackInSlot(PalamachineBlockEntity.OUTPUT).isEmpty(), "finished with the work of another recipe");
            helper.setBlock(CENTER, Blocks.AIR);
            helper.killAllEntities();
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void sticksAreRepairedFiveTimes(GameTestHelper helper) {
        PalamachineRecipe recipe = (PalamachineRecipe) helper.getLevel().getRecipeManager().byKey(new ResourceLocation("repalamod", "palamachine/heal_stick_repair")).orElseThrow();
        ItemStack stick = new ItemStack(ModItems.HEAL_STICK.get());
        List<ItemStack> five = new ArrayList<>(recipe.ingredients().stream().map(ingredient -> ingredient.getItems()[0].copy()).toList());
        five.set(0, stick);
        check(recipe.result(five).isEmpty(), "a new stick was repaired");
        for (int i = 0; i < 6; i++) {
            stick.setDamageValue(3);
            five.set(0, stick);
            ItemStack repaired = recipe.result(five);
            check(repaired.isEmpty() == (i == 5), "repair " + (i + 1) + ": " + repaired);
            if (i < 5) stick = repaired;
        }
        helper.succeed();
    }

    /** No two recipes may want the same five items: only the first would ever be made. */
    @GameTest(template = "empty")
    public static void palamachineRecipesDoNotHideEachOther(GameTestHelper helper) {
        List<PalamachineRecipe> recipes = helper.getLevel().getRecipeManager().getAllRecipesFor(MachineRegistry.PALAMACHINE_RECIPE.get());
        check(recipes.size() == 50, recipes.size() + " recipes");
        for (PalamachineRecipe recipe : recipes) {
            List<ItemStack> five = recipe.ingredients().stream().map(ingredient -> ingredient.getItems()[0].copy()).toList();
            if (recipe.repair()) five.get(0).setDamageValue(1);
            long makers = recipes.stream().filter(other -> !other.result(five).isEmpty()).count();
            check(makers == 1, recipe.id() + " shares its ingredients");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void crusherMakesOneResultFromSixteenFruits(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.CRUSHER.get());
        CrusherBlockEntity crusher = (CrusherBlockEntity) helper.getBlockEntity(CENTER);
        IItemHandler hopper = crusher.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).orElseThrow(IllegalStateException::new);
        check(hopper.insertItem(CrusherBlockEntity.INPUT, new ItemStack(ModItems.EGGPLANT.get(), 20), false).isEmpty(), "fruits refused");
        check(!hopper.insertItem(CrusherBlockEntity.OUTPUT, new ItemStack(ModItems.EGGPLANT.get()), false).isEmpty(), "output filled by a hopper");
        check(hopper.insertItem(CrusherBlockEntity.FUEL, new ItemStack(ModItems.AMETHYST_COAL.get()), false).isEmpty(), "coal refused");
        helper.runAfterDelay(30, () -> {
            check(crusher.items.getStackInSlot(CrusherBlockEntity.INPUT).getCount() == 20, "crushed with the coal of another line");
            hopper.insertItem(CrusherBlockEntity.FUEL, new ItemStack(ModItems.GOLD_MIXED_COAL.get()), false);
        });
        helper.runAfterDelay(60, () -> check(helper.getBlockState(CENTER).getValue(CrusherBlock.LIT), "not lit"));
        helper.runAfterDelay(400, () -> {
            check(crusher.items.getStackInSlot(CrusherBlockEntity.INPUT).getCount() == 4, "fruits left: " + crusher.items.getStackInSlot(CrusherBlockEntity.INPUT));
            ItemStack out = hopper.extractItem(CrusherBlockEntity.OUTPUT, 64, false);
            check(out.is(ModItems.AMETHYST_INGOT.get()) && out.getCount() == 1, "result: " + out);
            check(!helper.getBlockState(CENTER).getValue(CrusherBlock.LIT), "still lit without coal");
            helper.setBlock(CENTER, Blocks.AIR);
            helper.killAllEntities();
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void wornGearMeltsIntoLess(GameTestHelper helper) {
        ItemStack chestplate = new ItemStack(ModItems.PALADIUM_CHESTPLATE.get());
        int whole = GrinderMetal.PALADIUM.meltsInto(chestplate);
        chestplate.setDamageValue(chestplate.getMaxDamage() / 2);
        int worn = GrinderMetal.PALADIUM.meltsInto(chestplate);
        check(whole == 8 && worn == 4 && GrinderMetal.PALADIUM.meltsInto(new ItemStack(PALADIUM_BLOCK.get())) == 9, whole + " then " + worn);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void damageModifierHitsHarder(GameTestHelper helper) {
        ItemStack sword = new ItemStack(ModItems.PALADIUM_BROADSWORD.get());
        double before = damage(sword);
        int added = 0;
        while (Modifiers.canAdd(sword, Modifier.DAMAGE)) {
            Modifiers.add(sword, Modifier.DAMAGE);
            added++;
        }
        check(added == 3 && Math.abs(damage(sword) - before - 3) < 0.01, added + " modifiers, " + before + " then " + damage(sword));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void metalChestsKeepAndDropTheirContent(GameTestHelper helper) {
        for (RegistryObject<Block> block : java.util.List.of(ModBlocks.AMETHYST_CHEST, ModBlocks.ENDIUM_CHEST)) {
            helper.setBlock(CENTER, block.get());
            MetalChestBlockEntity chest = (MetalChestBlockEntity) helper.getBlockEntity(CENTER);
            int slots = ((MetalChestBlock) block.get()).slots;
            IItemHandler hopper = chest.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(IllegalStateException::new);
            check(hopper.getSlots() == slots && hopper.insertItem(slots - 1, new ItemStack(Items.DIAMOND, 7), false).isEmpty(), "hopper sees " + hopper.getSlots());
            var saved = chest.saveWithoutMetadata();
            chest.clearContent();
            chest.load(saved);
            check(chest.getItem(slots - 1).getCount() == 7, "last place not saved");
            Player player = helper.makeMockSurvivalPlayer();
            player.moveTo(Vec3.atCenterOf(helper.absolutePos(CENTER.north(2))));
            AbstractContainerMenu menu = chest.createMenu(1, player.getInventory(), player);
            check(menu.slots.size() == slots + 36 && menu.stillValid(player), "menu of " + menu.slots.size());
            menu.quickMoveStack(player, slots - 1);
            check(player.getInventory().countItem(Items.DIAMOND) == 7 && chest.isEmpty(), "shift click lost the diamonds");
            menu.removed(player);
            chest.setItem(0, new ItemStack(Items.EMERALD, 3));
            helper.setBlock(CENTER, Blocks.AIR);
            helper.assertItemEntityCountIs(Items.EMERALD, CENTER, 2, 3);
            helper.killAllEntities();
        }
        helper.succeed();
    }

    private static double damage(ItemStack stack) {
        return stack.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE).stream().mapToDouble(AttributeModifier::getAmount).sum();
    }

    @GameTest(template = "empty")
    public static void ripeCropsGiveTheirFruit(GameTestHelper helper) {
        helper.setBlock(CENTER, Blocks.FARMLAND);
        ModCropBlock crop = (ModCropBlock) ModBlocks.ORANGEBLUE_CROP.get();
        check(yields(helper, crop, 7, ModItems.ORANGEBLUE) > 0 && yields(helper, crop, 3, ModItems.ORANGEBLUE) == 0, "fruits");
        check(yields(helper, crop, 3, ModItems.ORANGEBLUE_SEEDS) == 1, "seeds");
        helper.succeed();
    }

    private static int yields(GameTestHelper helper, ModCropBlock crop, int age, RegistryObject<Item> item) {
        return Block.getDrops(crop.getStateForAge(age), helper.getLevel(), helper.absolutePos(CENTER.above()), null).stream()
                .filter(stack -> stack.is(item.get())).mapToInt(ItemStack::getCount).sum();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void spikesHurt(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.IRON_SPIKE.get());
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, CENTER.above());
        helper.runAfterDelay(30, () -> {
            check(pig.getHealth() < pig.getMaxHealth(), "not hurt");
            pig.discard();
            helper.killAllEntities();
            helper.succeed();
        });
    }

    private static void put(PalamachineBlockEntity machine, ItemLike... items) {
        for (int i = 0; i < items.length; i++) machine.items.setStackInSlot(i, new ItemStack(items[i]));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    /** One to three finds, never the block itself nor nothing. */
    @GameTest(template = "empty")
    public static void theRandomOreGivesOtherOres(GameTestHelper helper) {
        ItemStack pickaxe = new ItemStack(net.minecraft.world.item.Items.NETHERITE_PICKAXE);
        java.util.Set<net.minecraft.world.item.Item> seen = new java.util.HashSet<>();
        for (int i = 0; i < 200; i++) {
            List<ItemStack> drops = Block.getDrops(net.mew.repalamod.registry.ModBlocks.DEEPSLATE_RANDOM_ORE.get().defaultBlockState(), helper.getLevel(), helper.absolutePos(CENTER), null, null, pickaxe);
            check(!drops.isEmpty(), "nothing");
            drops.forEach(drop -> seen.add(drop.getItem()));
        }
        check(seen.size() >= 7 && !seen.contains(net.mew.repalamod.registry.ModBlocks.DEEPSLATE_RANDOM_ORE.get().asItem()), "finds: " + seen);
        helper.succeed();
    }

    /** The plan shown to the players is what the machine accepts, whichever way it looks. */
    @GameTest(template = "empty")
    public static void grinderPlanIsAValidGrinder(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2)).above(40);
        for (Direction front : Direction.Plane.HORIZONTAL) {
            var parts = net.mew.repalamod.content.grinder.GrinderStructure.parts(front);
            parts.forEach((offset, state) -> helper.getLevel().setBlock(pos.offset(offset), state, 2));
            boolean whole = net.mew.repalamod.content.grinder.GrinderStructure.isValid(helper.getLevel(), pos);
            helper.getLevel().setBlock(pos.offset(parts.keySet().iterator().next()), Blocks.STONE.defaultBlockState(), 2);
            boolean broken = net.mew.repalamod.content.grinder.GrinderStructure.isValid(helper.getLevel(), pos);
            parts.keySet().forEach(offset -> helper.getLevel().setBlock(pos.offset(offset), Blocks.AIR.defaultBlockState(), 2));
            if (parts.size() != 27 || !whole || broken) throw new net.minecraft.gametest.framework.GameTestAssertException(front + " " + parts.size() + " " + whole + " " + broken);
        }
        helper.succeed();
    }
}
