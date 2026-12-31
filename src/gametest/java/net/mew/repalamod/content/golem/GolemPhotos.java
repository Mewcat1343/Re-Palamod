package net.mew.repalamod.content.golem;

import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/** Golems, their windows, the box and the machine. */
public final class GolemPhotos {
    private static int shown;

    private GolemPhotos() {}

    private static GolemEntity golem(ServerPlayer player, double x, double z, GolemSheet sheet, ItemStack... gear) {
        GolemEntity golem = ModEntities.GUARDIAN_GOLEM.get().create(player.serverLevel());
        golem.moveTo(x, 210, z, 180, 0);
        golem.setYBodyRot(180);
        golem.setYHeadRot(180);
        sheet.owner = player.getUUID();
        for (ItemStack stack : gear) sheet.gear.set(stack.getItem() instanceof GolemItems.Cosmetic cosmetic ? cosmetic.slot : stack.getItem() instanceof GolemItems.Renamer ? GolemSheet.NAME : GolemSheet.WHITELIST, stack);
        golem.wake(sheet);
        golem.getEntityData();
        player.serverLevel().addFreshEntity(golem);
        return golem;
    }

    private static ItemStack named(String name) {
        ItemStack renamer = new ItemStack(ModItems.GUARDIAN_RENAMER.get());
        GolemItems.setName(renamer, name);
        return renamer;
    }

    public static void scene(ServerPlayer player, String name) {
        ServerLevel level = player.serverLevel();
        BlockPos corner = new BlockPos(player.getBlockX() & ~15, 210, player.getBlockZ() & ~15).offset(8, 0, 8);
        level.getEntitiesOfClass(Entity.class, new AABB(corner).inflate(40), entity -> entity instanceof GolemEntity).forEach(Entity::discard);
        for (BlockPos at : BlockPos.betweenClosed(corner.offset(-9, -1, -9), corner.offset(9, 6, 9))) level.setBlock(at, (at.getY() < 210 ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState(), 2);
        player.teleportTo(level, corner.getX() + 0.5, 210, corner.getZ() - 5.5, 0, 0);
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        if (name.equals("row")) {
            Object[][] row = {{}, {ModItems.GOLEM_SKIN_DIRTY, ModItems.GOLEM_HAT_FARMER}, {ModItems.GOLEM_SKIN_FUTURIST}, {ModItems.GOLEM_SKIN_STEAMPUNK, ModItems.GOLEM_HAT_LEPRECHAUN, ModItems.GOLEM_PARTICLES_FLAME}, {ModItems.GOLEM_SKIN_CHRISTMAS}, {}};
            for (int i = 0; i < row.length; i++) {
                ItemStack[] gear = new ItemStack[row[i].length + (i == 5 ? 1 : 0)];
                for (int j = 0; j < row[i].length; j++) gear[j] = new ItemStack(((net.minecraftforge.registries.RegistryObject<net.minecraft.world.item.Item>) row[i][j]).get());
                if (i == 5) gear[0] = named("Bernardo Protector R.Y");
                golem(player, corner.getX() + 6.5 - 2.4 * i, corner.getZ() + 2, new GolemSheet(), gear);
            }
            return;
        }
        if (name.equals("blocks")) {
            List<net.minecraft.world.level.block.Block> blocks = List.of(ModBlocks.GUARDIAN_BLOCK.get(), ModBlocks.GUARDIAN_KEEPER.get(), ModBlocks.FOOD_MACHINE.get(), ModBlocks.GUARDIAN_BOX_FRAME.get(), ModBlocks.GUARDIAN_BOX_BLOCK.get());
            for (int i = 0; i < blocks.size(); i++) level.setBlockAndUpdate(corner.offset(2 - i, 0, -2), blocks.get(i).defaultBlockState());
            player.getInventory().clearContent();
            for (var item : List.of(ModItems.GUARDIAN_STONE, ModItems.MINI_GOLEM, ModItems.GOLEM_FOOD, ModItems.GUARDIAN_WHITELIST, ModItems.GUARDIAN_RENAMER, ModItems.GUARDIAN_HAMMER, ModItems.WRENCH)) player.getInventory().add(new ItemStack(item.get()));
            player.teleportTo(level, corner.getX() + 0.5, 210, corner.getZ() - 4.5, 0, 25);
            return;
        }
        if (name.equals("keeper")) {
            level.setBlockAndUpdate(corner, ModBlocks.GUARDIAN_KEEPER.get().defaultBlockState());
            GolemKeeper.of(level.getServer()).stones(player.getUUID()).setItem(0, GolemItems.soul(new GolemSheet(), player.getDisplayName(), corner));
            use(player, corner);
            return;
        }
        if (name.equals("food")) {
            level.setBlockAndUpdate(corner, ModBlocks.FOOD_MACHINE.get().defaultBlockState());
            FoodMachineEntity machine = (FoodMachineEntity) level.getBlockEntity(corner);
            var saved = machine.saveWithoutMetadata();
            saved.putInt("Lava", 1300);
            machine.load(saved);
            machine.items.setStackInSlot(1, new ItemStack(Items.WHEAT, 64));
            machine.items.setStackInSlot(2, new ItemStack(Items.GRAVEL, 64));
            machine.items.setStackInSlot(3, new ItemStack(Items.BEEF, 64));
            use(player, corner);
            return;
        }
        if (name.startsWith("box")) {
            GolemBlocks.Box.SHAPE.parts(Direction.NORTH).forEach((at, state) -> level.setBlock(corner.above().offset(at), state, 2));
            if (name.equals("box_plan")) {
                for (int i = 0; i < 3; i++) level.removeBlock(corner.offset(i - 1, 2, 0), false);
                level.removeBlock(corner.offset(0, 2, 1), false);
                player.teleportTo(level, corner.getX() + 2.5, 212, corner.getZ() - 4.5, 30, 20);
                return;
            }
            GuardianBoxEntity box = (GuardianBoxEntity) level.getBlockEntity(corner.above());
            for (int i = 0; i < 2; i++) box.items.setStackInSlot(i, GolemItems.write(new ItemStack(ModItems.MINI_GOLEM.get()), GolemTests.learned(GolemSkill.TITANE_MAKER, GolemSkill.INBOX)));
            box.items.setStackInSlot(3, new ItemStack(ModItems.GOLEM_FOOD.get(), 60));
            box.items.setStackInSlot(6, new ItemStack(ModItems.TITANE_INGOT.get(), 42));
            box.choose(2);
            player.teleportTo(level, corner.getX() + 0.5, 210, corner.getZ() - 3.5, 0, 0);
            use(player, corner.above());
            return;
        }
        GolemSheet sheet = GolemTests.learned(GolemSkill.STORAGE, GolemSkill.WITHER_HUNTER, GolemSkill.ADVANCED_RESISTANCE, GolemSkill.SPECIALIZED_RESISTANCE, GolemSkill.MAGICIAN);
        sheet.gain(30_000);
        GolemEntity golem = golem(player, corner.getX() + 0.5, corner.getZ() - 2, sheet, named("Bernardo"), new ItemStack(ModItems.GUARDIAN_WHITELIST.get()), new ItemStack(ModItems.GOLEM_HAT_FARMER.get()));
        golem.storage.setItem(0, new ItemStack(Items.DIAMOND, 12));
        shown = golem.getId();
        if (name.equals("profile")) Golems.open(player, golem, false);
        if (name.equals("bags")) Golems.open(player, golem, true);
    }

    private static void use(ServerPlayer player, BlockPos pos) {
        player.serverLevel().getBlockState(pos).use(player.serverLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter(), Direction.NORTH, pos, false));
    }

    public static void client(Minecraft minecraft, String name, int step) {
        if (step == 4 && (name.equals("row") || name.equals("blocks") || name.equals("box_plan"))) minecraft.setScreen(null);
        if (step == 6 && name.equals("box_plan")) net.mew.repalamod.content.block.Multiblock.onIncomplete.show(GolemBlocks.Box.SHAPE, new BlockPos(minecraft.player.getBlockX() - 2, 211, minecraft.player.getBlockZ() + 5), Direction.NORTH);
        if (step == (name.equals("box_plan") ? 49 : 1)) net.mew.repalamod.client.grinder.GrinderBlueprint.clear();
        if (step != 12 || !(minecraft.level.getEntity(shown) instanceof GolemEntity golem)) return;
        if (name.equals("tree")) minecraft.setScreen(new net.mew.repalamod.client.golem.GolemTreeScreen(golem));
        if (name.equals("tree_top")) {
            minecraft.setScreen(new net.mew.repalamod.client.golem.GolemTreeScreen(golem));
            minecraft.screen.mouseScrolled(100, 100, 6);
            for (int i = 0; i < 6; i++) minecraft.screen.mouseScrolled(100, 100, 1);
        }
        if (name.startsWith("choice")) {
            minecraft.setScreen(new net.mew.repalamod.client.golem.GolemChoiceScreen(golem));
            if (name.length() > 6) minecraft.screen.mouseClicked((minecraft.getWindow().getGuiScaledWidth() - 420) / 2.0 + 385, (minecraft.getWindow().getGuiScaledHeight() - 220) / 2.0 + 55 + 23 * (name.charAt(6) - '0'), 0);
        }
        if (name.equals("rename")) minecraft.setScreen(new net.mew.repalamod.client.golem.RenamerScreen("Bernardo"));
        if (name.equals("book")) minecraft.setScreen(new net.mew.repalamod.client.golem.FoodBookScreen());
    }
}
