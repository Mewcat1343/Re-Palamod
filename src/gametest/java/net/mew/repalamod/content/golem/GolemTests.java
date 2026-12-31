package net.mew.repalamod.content.golem;

import com.mojang.authlib.GameProfile;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class GolemTests {
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);

    private static FakePlayer player(GameTestHelper helper, String name) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name));
        player.setGameMode(GameType.SURVIVAL);
        BlockPos at = helper.absolutePos(CENTER);
        player.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, 0, 0);
        return player;
    }

    /** A golem that learnt these skills and those before them, whatever they cost. */
    static GolemSheet learned(GolemSkill... skills) {
        GolemSheet sheet = new GolemSheet();
        for (GolemSkill skill : skills) learn(sheet, skill);
        return sheet;
    }

    private static void learn(GolemSheet sheet, GolemSkill skill) {
        if (skill == null || sheet.has(skill)) return;
        learn(sheet, skill.before);
        sheet.points = 99;
        sheet.learn(skill);
        sheet.points = 0;
    }

    private static ItemStack craft(GameTestHelper helper, ItemStack... grid) {
        TransientCraftingContainer table = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override
            public ItemStack quickMoveStack(Player player, int slot) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return true;
            }
        }, 3, 3);
        for (int i = 0; i < grid.length; i++) table.setItem(i, grid[i]);
        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, table, helper.getLevel()).map(recipe -> recipe.assemble(table, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    @GameTest(template = "empty", batch = "golem_birth")
    public static void golemIsBornFedAndComesBack(GameTestHelper helper) {
        var level = helper.getLevel();
        FakePlayer owner = player(helper, "golem_owner"), other = player(helper, "golem_other");
        GolemKeeper.of(level.getServer()).stones(owner.getUUID()).clearContent();
        BlockPos heart = helper.absolutePos(CENTER).above(), below = heart.below();
        level.setBlockAndUpdate(heart, ModBlocks.GUARDIAN_BLOCK.get().defaultBlockState());
        var metal = ModBlocks.PALADIUM_SET.block().get().defaultBlockState();
        for (BlockPos pos : List.of(heart.east(), heart.west())) level.setBlockAndUpdate(pos, metal);
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.GUARDIAN_STONE.get(), 1));
        BlockHitResult hit = new BlockHitResult(heart.getCenter(), Direction.NORTH, heart, false);
        level.getBlockState(heart).use(level, owner, InteractionHand.MAIN_HAND, hit);
        check(level.getBlockState(heart).is(ModBlocks.GUARDIAN_BLOCK.get()) && !owner.getMainHandItem().isEmpty(), "born without its third block");
        level.setBlockAndUpdate(below, metal);
        level.getBlockState(heart).use(level, owner, InteractionHand.MAIN_HAND, hit);
        List<GolemEntity> born = level.getEntitiesOfClass(GolemEntity.class, new AABB(heart).inflate(3));
        check(born.size() == 1 && level.isEmptyBlock(heart) && level.isEmptyBlock(below) && owner.getMainHandItem().isEmpty(), "not born: " + born.size());
        GolemEntity golem = born.get(0);
        check(golem.sheet().isOwner(owner) && golem.waking() == GolemEntity.WAKING_TIME && golem.getHealth() == 100, "not half alive: " + golem.getHealth());
        check(!Golems.hasRoom(level, heart, new GolemSheet()), "a second golem in the chunk");
        GolemSheet farm = learned(GolemSkill.MULTIPLICATION);
        check(farm.crowd() == 64 && !Golems.hasRoom(level, heart, farm), "a farm next to a fighter");

        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModBlocks.PALADIUM_SET.block().get(), 64));
        golem.mobInteract(owner, InteractionHand.MAIN_HAND);
        check(golem.sheet().part == 270 && golem.sheet().level == 0 && owner.getMainHandItem().getCount() == 63, "one block: " + golem.sheet().part);
        owner.setShiftKeyDown(true);
        golem.mobInteract(owner, InteractionHand.MAIN_HAND);
        owner.setShiftKeyDown(false);
        check(golem.sheet().level > 5 && golem.sheet().points == golem.sheet().level && owner.getMainHandItem().isEmpty(), "whole stack: level " + golem.sheet().level);
        check(golem.getMaxHealth() == Math.min(1024, golem.sheet().health()), "health " + golem.getMaxHealth());

        ItemStack list = new ItemStack(ModItems.GUARDIAN_WHITELIST.get()), name = new ItemStack(ModItems.GUARDIAN_RENAMER.get());
        check(golem.canAttack(other) && !golem.canAttack(owner), "enemies");
        GolemItems.setNames(list, List.of("Golem_Other"));
        GolemItems.setName(name, "§cBernardo Protector R.Y");
        golem.sheet().gear.set(GolemSheet.WHITELIST, list);
        golem.sheet().gear.set(GolemSheet.NAME, name);
        golem.changed();
        check(!golem.canAttack(other) && !golem.mayManage(other) && golem.getDisplayName().getString().equals("cBernardo Protector R.Y"), "friends or name: " + golem.getDisplayName().getString());

        int reached = golem.sheet().level;
        other.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.GUARDIAN_HAMMER.get()));
        golem.mobInteract(other, InteractionHand.MAIN_HAND);
        check(golem.isAlive(), "killed by a friend");
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.GUARDIAN_HAMMER.get()));
        golem.mobInteract(owner, InteractionHand.MAIN_HAND);
        check(!golem.isAlive() && owner.getMainHandItem().getDamageValue() == 1, "hammer");
        ItemStack soul = GolemKeeper.of(level.getServer()).stones(owner.getUUID()).getItem(0);
        GolemSheet kept = GolemItems.read(soul);
        check(kept != null && kept.level == reached && kept.name().startsWith("cBernardo"), "soul lost");

        ItemStack block = new ItemStack(ModBlocks.PALADIUM_SET.block().get()), none = ItemStack.EMPTY;
        ItemStack mini = craft(helper, block, soul.copy(), block, none, block);
        check(mini.is(ModItems.MINI_GOLEM.get()) && GolemItems.read(mini).level == reached, "no mini golem");
        check(craft(helper, block, new ItemStack(ModItems.GUARDIAN_STONE.get()), block, none, block).isEmpty(), "mini golem without a soul");
        GolemSheet worn = GolemItems.read(mini);
        worn.durability = 3;
        GolemItems.write(mini, worn);
        ItemStack fixed = craft(helper, new ItemStack(ModItems.WRENCH.get()), none, none, mini, none, none, block);
        check(fixed.is(ModItems.MINI_GOLEM.get()) && GolemItems.read(fixed).durability == GolemSheet.DURABILITY && GolemItems.read(fixed).level == reached, "not repaired");
        GolemKeeper.of(level.getServer()).stones(owner.getUUID()).clearContent();
        helper.killAllEntities();
        done(helper);
    }

    @GameTest(template = "empty")
    public static void golemSkillsFollowTheTree(GameTestHelper helper) {
        GolemSheet sheet = new GolemSheet();
        sheet.gain(999);
        check(sheet.level == 0, "level too early");
        sheet.gain(1);
        check(sheet.level == 1 && sheet.points == 1 && sheet.part == 0 && GolemSheet.step(2) == 1050, "first level");
        check(!sheet.learn(GolemSkill.FIGHTER) && !sheet.learn(GolemSkill.WAR) && sheet.learn(GolemSkill.GOLEMANCY) && sheet.points == 0, "order");
        check(sheet.learn(GolemSkill.WAR) && !sheet.canLearn(GolemSkill.FARMER) && sheet.learn(GolemSkill.UTILS), "the two paths");
        sheet.gain(5_000_000);
        check(sheet.level == GolemSheet.MAX_LEVEL && sheet.points == 39 && sheet.part == 0, "last level " + sheet.points);
        check(sheet.health() == 5200 && sheet.damage() == 16, "strength " + sheet.health() + " " + sheet.damage());
        sheet = learned(GolemSkill.BERSERKER, GolemSkill.ACCELERATION);
        check(sheet.health() == 220 && Math.abs(sheet.damage() - 6.6F) < 0.01F && sheet.speed() == 0.2875D, "fighter");
        sheet = learned(GolemSkill.TITANE_MAKER);
        check(sheet.metal() == GolemMetal.TITANE && sheet.damage() == 0 && sheet.speed() == 0 && sheet.crowd() == 2, "farmer " + sheet.metal());
        sheet.choose(GolemChoice.METAL, 1);
        sheet.choose(GolemChoice.METAL, 9);
        GolemSheet back = GolemSheet.load(sheet.save());
        check(back.metal() == GolemMetal.IRON && back.has(GolemSkill.TITANE_MAKER) && !back.has(GolemSkill.PALADIUM_MAKER), "not saved");
        for (GolemSkill skill : GolemSkill.VALUES) check(skill.before == null || skill.before.ordinal() < skill.ordinal(), skill + " before " + skill.before);
        done(helper);
    }

    @GameTest(template = "empty", batch = "golem_work")
    public static void golemMakesMetalAndWearsOut(GameTestHelper helper) {
        FakePlayer owner = player(helper, "golem_farmer");
        GolemEntity golem = helper.spawn(ModEntities.GUARDIAN_GOLEM.get(), CENTER);
        GolemSheet sheet = learned(GolemSkill.IRON_MAKER, GolemSkill.SHIELD);
        sheet.owner = owner.getUUID();
        sheet.wear[0] = GolemSheet.WEAR - 1;
        golem.wake(sheet);
        float before = golem.getHealth();
        golem.hurt(helper.getLevel().damageSources().explosion(null, null), 50);
        check(golem.getHealth() == before, "shield");
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.GOLEM_FOOD.get(), 2));
        golem.mobInteract(owner, InteractionHand.MAIN_HAND);
        golem.mobInteract(owner, InteractionHand.MAIN_HAND);
        helper.assertItemEntityCountIs(Items.IRON_INGOT, CENTER, 3, 10);
        check(owner.getMainHandItem().getCount() == 1 && golem.sheet().broken() == GolemMetal.IRON, "not worn out");
        owner.getInventory().clearContent();
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WRENCH.get()));
        owner.getInventory().setItem(5, new ItemStack(Items.IRON_BLOCK, 63));
        golem.mobInteract(owner, InteractionHand.MAIN_HAND);
        check(golem.sheet().broken() != null, "repaired for less");
        owner.getInventory().setItem(6, new ItemStack(Items.IRON_BLOCK, 3));
        golem.mobInteract(owner, InteractionHand.MAIN_HAND);
        check(golem.sheet().broken() == null && owner.getInventory().countItem(Items.IRON_BLOCK) == 2 && owner.getMainHandItem().is(ModItems.WRENCH.get()), "wrench");
        helper.killAllEntities();
        done(helper);
    }

    @GameTest(template = "empty", batch = "golem_fight")
    public static void golemOfFortyLevelsTakesRealDamage(GameTestHelper helper) {
        GolemEntity golem = helper.spawn(ModEntities.GUARDIAN_GOLEM.get(), CENTER);
        GolemSheet sheet = new GolemSheet();
        sheet.owner = UUID.nameUUIDFromBytes("golem_tank".getBytes());
        sheet.gain(5_000_000);
        golem.wake(sheet);
        golem.getEntityData();
        float before = golem.life();
        check(golem.getMaxHealth() == 1024 && Math.abs(before - 2600) < 1, "half of 5200: " + before);
        golem.hurt(helper.getLevel().damageSources().generic(), 100);
        check(Math.abs(before - golem.life() - 80) < 1, "80 of 100 while it wakes: " + (before - golem.life()));
        var tag = new net.minecraft.nbt.CompoundTag();
        golem.saveWithoutId(tag);
        float now = golem.life();
        GolemEntity copy = ModEntities.GUARDIAN_GOLEM.get().create(helper.getLevel());
        copy.load(tag);
        check(Math.abs(copy.life() - now) < 1 && copy.sheet().level == 40 && copy.waking() == golem.waking(), "after a restart: " + copy.life());
        golem.discard();
        done(helper);
    }

    private static GolemEntity awake(GameTestHelper helper, BlockPos pos, String owner, GolemSheet sheet) {
        GolemEntity golem = helper.spawn(ModEntities.GUARDIAN_GOLEM.get(), pos);
        sheet.owner = UUID.nameUUIDFromBytes(owner.getBytes());
        golem.wake(sheet);
        var tag = golem.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        tag.putInt("Waking", 0);
        golem.load(tag);
        return golem;
    }

    @GameTest(template = "empty", batch = "golem_war", timeoutTicks = 300)
    public static void golemsOfTwoOwnersFight(GameTestHelper helper) {
        GolemEntity one = awake(helper, new BlockPos(2, 2, 4), "golem_red", learned(GolemSkill.MAGICIAN, GolemSkill.CARNAGE)), two = awake(helper, new BlockPos(6, 2, 4), "golem_blue", new GolemSheet());
        GolemEntity quiet = ModEntities.GUARDIAN_GOLEM.get().create(helper.getLevel());
        quiet.wake(learned(GolemSkill.PACIFICATION));
        check(!quiet.canAttack(one) && one.canAttack(two), "who fights");
        helper.succeedWhen(() -> {
            check(one.life() < 109 && two.life() < 99, "no fight: " + one.life() + " " + two.life());
            helper.killAllEntities();
        });
    }

    @GameTest(template = "empty", batch = "golem_mad", timeoutTicks = 400)
    public static void madGolemGoesThroughWalls(GameTestHelper helper) {
        for (int x = 1; x <= 7; x++) for (int y = 2; y <= 5; y++) helper.setBlock(new BlockPos(x, y, 5), Blocks.GLASS);
        GolemEntity mad = awake(helper, new BlockPos(4, 2, 2), "golem_mad", learned(GolemSkill.MAD_GOLEM));
        var cow = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.COW, new BlockPos(4, 2, 7));
        cow.setPersistenceRequired();
        helper.succeedWhen(() -> {
            check(cow.getHealth() < cow.getMaxHealth(), "the cow is safe, target " + mad.getTarget());
            mad.kill();
            check(GolemKeeper.of(helper.getLevel().getServer()).stones(UUID.nameUUIDFromBytes("golem_mad".getBytes())).isEmpty(), "a mad golem kept its soul");
            helper.killAllEntities();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void guardianBoxFeedsItsGolems(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(4, 3, 3));
        GolemBlocks.Box.SHAPE.parts(Direction.NORTH).forEach((at, state) -> level.setBlock(pos.offset(at), state, 2));
        check(GolemBlocks.Box.SHAPE.isValid(level, pos) && GolemBlocks.Box.SHAPE.parts(Direction.NORTH).values().stream().filter(state -> state.is(ModBlocks.GUARDIAN_BOX_FRAME.get())).count() == 25, "shape");
        GuardianBoxEntity box = (GuardianBoxEntity) level.getBlockEntity(pos);
        ItemStack wild = GolemItems.write(new ItemStack(ModItems.MINI_GOLEM.get()), learned(GolemSkill.TITANE_MAKER));
        ItemStack strong = GolemItems.write(new ItemStack(ModItems.MINI_GOLEM.get()), learned(GolemSkill.TITANE_MAKER, GolemSkill.INBOX)), weak = GolemItems.write(new ItemStack(ModItems.MINI_GOLEM.get()), learned(GolemSkill.AMETHYST_MAKER, GolemSkill.INBOX));
        check(!box.items.isItemValid(0, wild) && box.items.isItemValid(0, strong) && !box.items.isItemValid(3, strong), "who may enter");
        box.items.setStackInSlot(0, strong);
        check(box.best() == 2, "alone: " + box.best());
        box.items.setStackInSlot(1, weak);
        check(box.best() == 1, "the weakest: " + box.best());
        var hopper = box.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(IllegalStateException::new);
        check(!hopper.insertItem(2, strong.copy(), true).isEmpty() && hopper.insertItem(4, new ItemStack(ModItems.GOLEM_FOOD.get(), 3), false).isEmpty(), "hopper");
        box.choose(3);
        box.hurry();
        helper.succeedWhen(() -> {
            check(box.items.getStackInSlot(6).is(ModItems.AMETHYST_INGOT.get()) && box.items.getStackInSlot(6).getCount() == 10, "made " + box.items.getStackInSlot(6));
            check(box.items.getStackInSlot(4).getCount() == 1 && GolemItems.read(box.items.getStackInSlot(0)).durability == 143, "food or wear");
            helper.killAllEntities();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void foodMachineKnowsTheBook(GameTestHelper helper) {
        check(kibbles(Items.MELON_SLICE, Items.COBBLESTONE, Items.ROTTEN_FLESH) == 5 && kibbles(Items.WHEAT, Items.STONE, Items.ROTTEN_FLESH) == 5, "snack");
        check(kibbles(Items.POTATO, Items.GRAVEL, Items.ROTTEN_FLESH) == 8 && kibbles(Items.MELON_SLICE, Items.GRAVEL, Items.BEEF) == 8, "meal");
        check(kibbles(Items.WHEAT, Items.GRAVEL, Items.BEEF) == 16 && kibbles(Items.APPLE, Items.MOSSY_COBBLESTONE, Items.EGG) == 16, "feast");
        check(kibbles(Items.POTATO, Items.GRAVEL, Items.BEEF) == 0 && kibbles(Items.DIRT, Items.GRAVEL, Items.BEEF) == 0, "nothing");
        helper.setBlock(CENTER, ModBlocks.FOOD_MACHINE.get());
        FoodMachineEntity machine = (FoodMachineEntity) helper.getBlockEntity(CENTER);
        machine.items.setStackInSlot(0, new ItemStack(Items.LAVA_BUCKET));
        machine.items.setStackInSlot(1, new ItemStack(Items.WHEAT, 3));
        machine.items.setStackInSlot(2, new ItemStack(Items.GRAVEL, 3));
        machine.items.setStackInSlot(3, new ItemStack(Items.BEEF, 3));
        helper.succeedWhen(() -> check(machine.items.getStackInSlot(4).is(ModItems.GOLEM_FOOD.get()) && machine.items.getStackInSlot(4).getCount() == 48 && machine.items.getStackInSlot(1).isEmpty() && machine.items.getStackInSlot(0).is(Items.BUCKET), "made " + machine.items.getStackInSlot(4)));
    }

    private static int kibbles(net.minecraft.world.item.Item fibre, net.minecraft.world.item.Item mineral, net.minecraft.world.item.Item protein) {
        return FoodMachineEntity.kibbles(new ItemStack(fibre), new ItemStack(mineral), new ItemStack(protein));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static void done(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(1, 2, 1), new BlockPos(7, 6, 7))) helper.setBlock(pos, Blocks.AIR);
        helper.succeed();
    }
}
