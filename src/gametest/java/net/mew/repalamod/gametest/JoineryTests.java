package net.mew.repalamod.gametest;

import net.mew.repalamod.content.wood.ModBoatEntity;
import net.mew.repalamod.content.wood.ModChestBoatEntity;
import net.mew.repalamod.material.Joinery;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Doors, signs and boats of our woods. */
@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class JoineryTests {
    private static final BlockPos CENTER = new BlockPos(4, 1, 4);

    /** Fire, compost, pots and dispensers know the blocks of the mod. */
    @GameTest(template = "empty")
    public static void theGameKnowsTheMod(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos at = helper.absolutePos(CENTER);
        check(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation("repalamod", "maple_planks")).defaultBlockState().getFlammability(level, at, net.minecraft.core.Direction.UP) == 20, "maple does not burn");
        check(!net.mew.repalamod.registry.ModBlocks.PALADIUM_PORTAL_BLOCK.get().defaultBlockState().isFlammable(level, at, net.minecraft.core.Direction.UP), "paladium burns");
        check(net.minecraft.world.level.block.ComposterBlock.COMPOSTABLES.getFloat(net.mew.repalamod.registry.ModBlocks.ABSINTHE.get().asItem()) > 0.6F, "absinthe is no compost");
        net.mew.repalamod.registry.ModBlocks.POTTED.forEach((plant, pot) -> {
            level.setBlockAndUpdate(at, net.minecraft.world.level.block.Blocks.FLOWER_POT.defaultBlockState());
            var player = helper.makeMockSurvivalPlayer();
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(plant.get()));
            level.getBlockState(at).use(level, player, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at), net.minecraft.core.Direction.UP, at, false));
            check(level.getBlockState(at).is(pot.get()), plant.getId() + " does not go in a pot");
            check(net.minecraft.world.level.block.Block.getDrops(level.getBlockState(at), level, at, null).size() == 2, plant.getId() + " or its pot is lost");
        });
        level.setBlockAndUpdate(at, net.minecraft.world.level.block.Blocks.DISPENSER.defaultBlockState().setValue(net.minecraft.world.level.block.DispenserBlock.FACING, net.minecraft.core.Direction.UP));
        var dispenser = (net.minecraft.world.level.block.entity.DispenserBlockEntity) level.getBlockEntity(at);
        for (var each : java.util.List.of(net.mew.repalamod.registry.ModItems.DYNAMITE, net.mew.repalamod.registry.ModItems.ANGELIC_WATER_BUCKET)) {
            dispenser.setItem(0, new ItemStack(each.get()));
            level.getBlockState(at).tick(level, at, level.random);
        }
        check(level.getEntitiesOfClass(net.mew.repalamod.content.explosive.DynamiteEntity.class, new net.minecraft.world.phys.AABB(at).inflate(3)).size() == 1, "no dynamite");
        level.getEntitiesOfClass(net.mew.repalamod.content.explosive.DynamiteEntity.class, new net.minecraft.world.phys.AABB(at).inflate(3)).forEach(net.minecraft.world.entity.Entity::discard);
        check(level.getFluidState(at.above()).getType() == net.mew.repalamod.registry.ModFluids.ANGELIC_WATER.get() && dispenser.getItem(0).is(net.minecraft.world.item.Items.BUCKET), "no water: " + dispenser.getItem(0));
        level.setBlockAndUpdate(at.above(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    /** The five metals decorate armour, those of the mod and of the game alike. */
    @GameTest(template = "empty")
    public static void theMetalsTrimArmour(GameTestHelper helper) {
        var level = helper.getLevel();
        for (String armour : new String[] {"repalamod:paladium_chestplate", "minecraft:diamond_chestplate"}) {
            for (String metal : new String[] {"amethyst", "titane", "paladium", "green_paladium", "endium"}) {
                var table = new net.minecraft.world.SimpleContainer(new ItemStack(net.minecraft.world.item.Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE),
                        new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(armour))),
                        new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("repalamod", metal + "_ingot"))));
                ItemStack made = level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMITHING, table, level).map(recipe -> recipe.assemble(table, level.registryAccess())).orElse(ItemStack.EMPTY);
                check(net.minecraft.world.item.armortrim.ArmorTrim.getTrim(level.registryAccess(), made).isPresent(), metal + " does not trim " + armour);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void signsKeepTheirText(GameTestHelper helper) {
        check(ModBlocks.JOINERY.size() == 6, "woods: " + ModBlocks.JOINERY.size());
        for (Joinery wood : ModBlocks.JOINERY) {
            helper.setBlock(CENTER, Blocks.STONE);
            helper.setBlock(CENTER.above(), wood.sign().get());
            BlockPos pos = helper.absolutePos(CENTER.above());
            check(helper.getLevel().getBlockEntity(pos) instanceof SignBlockEntity, wood.name() + ": no text");
            SignBlockEntity sign = (SignBlockEntity) helper.getLevel().getBlockEntity(pos);
            check(sign.getType().isValid(sign.getBlockState()), wood.name() + ": wrong type");
            sign.setText(sign.getFrontText().setMessage(0, Component.literal("Base")), true);
            SignBlockEntity copy = (SignBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(pos, sign.getBlockState(), sign.saveWithFullMetadata());
            check(copy != null && copy.getFrontText().getMessage(0, false).getString().equals("Base"), wood.name() + ": text lost");
            check(sign.getBlockState().is(BlockTags.SIGNS) && wood.door().get().defaultBlockState().is(BlockTags.WOODEN_DOORS) && wood.trapdoor().get().defaultBlockState().is(BlockTags.TRAPDOORS), wood.name() + ": tags");
            check(sign.getBlockState().is(BlockTags.MINEABLE_WITH_AXE) && wood.door().get().defaultBlockState().is(BlockTags.MINEABLE_WITH_AXE), wood.name() + ": no axe");
        }
        helper.succeed();
    }

    /** Under a block or on a wall, with a text, and six for six stripped logs and two chains. */
    @GameTest(template = "empty")
    public static void signsHang(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(CENTER.above());
        for (Joinery wood : ModBlocks.JOINERY) {
            for (Block block : new Block[] {wood.hangingSign().get(), wood.wallHangingSign().get()}) {
                helper.setBlock(CENTER.above(2), Blocks.STONE);
                helper.setBlock(CENTER.above(), block);
                check(level.getBlockEntity(pos) instanceof SignBlockEntity sign && sign.getType().isValid(sign.getBlockState()), wood.name() + ": no text on " + block);
                SignBlockEntity sign = (SignBlockEntity) level.getBlockEntity(pos);
                sign.setText(sign.getFrontText().setMessage(0, Component.literal("Base")), true);
                SignBlockEntity copy = (SignBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(pos, sign.getBlockState(), sign.saveWithFullMetadata());
                check(copy != null && copy.getFrontText().getMessage(0, false).getString().equals("Base"), wood.name() + ": text lost on " + block);
                check(sign.getBlockState().is(BlockTags.ALL_HANGING_SIGNS) && sign.getBlockState().is(BlockTags.MINEABLE_WITH_AXE), wood.name() + ": tags of " + block);
                check(Block.getDrops(sign.getBlockState(), level, pos, null).stream().allMatch(drop -> drop.is(wood.hangingSign().get().asItem())) && Block.getDrops(sign.getBlockState(), level, pos, null).size() == 1, wood.name() + ": drops of " + block);
            }
            var recipe = level.getRecipeManager().byKey(new net.minecraft.resources.ResourceLocation("repalamod", wood.name() + "_hanging_sign")).orElseThrow();
            check(recipe.getResultItem(level.registryAccess()).is(wood.hangingSign().get().asItem()) && recipe.getResultItem(level.registryAccess()).getCount() == 6, wood.name() + ": recipe");
            check(recipe.getIngredients().stream().noneMatch(each -> !each.isEmpty() && each.getItems()[0].is(net.minecraft.world.item.Items.BARRIER)), wood.name() + ": unknown ingredient");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void doorsStandAndDropOnce(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        Joinery maple = ModBlocks.JOINERY.stream().filter(wood -> wood.name().equals("maple")).findFirst().orElseThrow();
        helper.setBlock(CENTER, Blocks.STONE);
        ItemStack door = new ItemStack(maple.door().get());
        player.setItemInHand(InteractionHand.MAIN_HAND, door);
        BlockPos floor = helper.absolutePos(CENTER);
        door.useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false)));
        helper.assertBlockPresent(maple.door().get(), CENTER.above());
        helper.assertBlockPresent(maple.door().get(), CENTER.above(2));
        int drops = 0;
        for (int i = 1; i <= 2; i++) drops += Block.getDrops(helper.getBlockState(CENTER.above(i)), helper.getLevel(), floor.above(i), null).stream().mapToInt(ItemStack::getCount).sum();
        check(drops == 1, drops + " doors dropped");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void boatsRememberTheirWood(GameTestHelper helper) {
        for (Joinery wood : ModBlocks.JOINERY) {
            CompoundTag tag = new CompoundTag();
            tag.putString("Wood", wood.name());
            ModBoatEntity boat = net.mew.repalamod.registry.ModEntities.BOAT.get().create(helper.getLevel());
            CompoundTag full = boat.saveWithoutId(new CompoundTag());
            full.merge(tag);
            boat.load(full);
            check(boat.getDropItem() == wood.boat().get(), wood.name() + " gives " + boat.getDropItem());
        }
        helper.succeed();
    }

    /** Crafted from the boat, placed by hand, saved with its wood and its things, and broken without losing any. */
    @GameTest(template = "empty")
    public static void chestBoatsKeepTheirThings(GameTestHelper helper) {
        var level = helper.getLevel();
        var area = new net.minecraft.world.phys.AABB(helper.absolutePos(CENTER)).inflate(4);
        helper.setBlock(CENTER, Blocks.STONE);
        BlockPos floor = helper.absolutePos(CENTER);
        for (Joinery wood : ModBlocks.JOINERY) {
            var table = new net.minecraft.world.inventory.TransientCraftingContainer(new net.minecraft.world.inventory.AbstractContainerMenu(null, 0) {
                @Override
                public ItemStack quickMoveStack(Player player, int slot) {
                    return ItemStack.EMPTY;
                }

                @Override
                public boolean stillValid(Player player) {
                    return true;
                }
            }, 2, 1, net.minecraft.core.NonNullList.of(ItemStack.EMPTY, new ItemStack(net.minecraft.world.item.Items.CHEST), new ItemStack(wood.boat().get())));
            ItemStack made = level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, table, level).map(recipe -> recipe.assemble(table, level.registryAccess())).orElse(ItemStack.EMPTY);
            check(made.is(wood.chestBoat().get()) && made.is(net.minecraft.tags.ItemTags.CHEST_BOATS), wood.name() + " and a chest make " + made);

            Player player = helper.makeMockSurvivalPlayer();
            player.moveTo(floor.getX() + 0.5, floor.getY() + 3.5, floor.getZ() + 0.5, 0, 90);
            player.setItemInHand(InteractionHand.MAIN_HAND, made);
            made.use(level, player, InteractionHand.MAIN_HAND);
            var placed = level.getEntitiesOfClass(ModChestBoatEntity.class, area);
            check(placed.size() == 1 && player.getMainHandItem().isEmpty(), wood.name() + ": " + placed.size() + " boats placed");
            placed.get(0).setItem(26, new ItemStack(net.minecraft.world.item.Items.DIAMOND, 5));
            CompoundTag saved = placed.get(0).saveWithoutId(new CompoundTag());
            placed.get(0).clearContent();
            placed.get(0).discard();

            ModChestBoatEntity boat = net.mew.repalamod.registry.ModEntities.CHEST_BOAT.get().create(level);
            boat.load(saved);
            check(boat.getItem(26).getCount() == 5, wood.name() + ": chest emptied by a save");
            level.addFreshEntity(boat);
            boat.hurt(level.damageSources().playerAttack(player), 100);
            var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area);
            check(drops.stream().anyMatch(drop -> drop.getItem().is(wood.chestBoat().get())), wood.name() + ": no boat back, " + drops);
            check(drops.stream().filter(drop -> drop.getItem().is(net.minecraft.world.item.Items.DIAMOND)).mapToInt(drop -> drop.getItem().getCount()).sum() == 5, wood.name() + ": things lost, " + drops);
            drops.forEach(net.minecraft.world.entity.Entity::discard);
        }
        helper.succeed();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
