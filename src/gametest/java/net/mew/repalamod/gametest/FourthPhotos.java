package net.mew.repalamod.gametest;

import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/** The blocks and windows of the fourth list. */
final class FourthPhotos {
    private static BlockPos ground;

    private FourthPhotos() {}

    static void scene(ServerPlayer player, String name) {
        ServerLevel level = player.serverLevel();
        player.closeContainer();
        player.removeAllEffects();
        if (ground == null) ground = new BlockPos(player.getBlockX(), 220, player.getBlockZ());
        for (BlockPos at : BlockPos.betweenClosed(ground.offset(-10, -1, -10), ground.offset(10, 8, 10))) level.setBlockAndUpdate(at, (at.getY() < ground.getY() ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState());
        level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new net.minecraft.world.phys.AABB(ground).inflate(24), entity -> !(entity instanceof ServerPlayer)).forEach(net.minecraft.world.entity.Entity::discard);
        switch (name) {
            case "geodes" -> {
                List<Block> closed = List.of(ModBlocks.COMMON_GEODE.get(), ModBlocks.RARE_GEODE.get(), ModBlocks.EPIC_GEODE.get(), ModBlocks.LEGENDARY_GEODE.get());
                for (int i = 0; i < closed.size(); i++) level.setBlockAndUpdate(ground.offset(2 - i, 0, 0), closed.get(i).defaultBlockState());
                level.setBlockAndUpdate(ground.offset(3, 0, 3), ModBlocks.GEODE_CRACKER.get().defaultBlockState());
                level.setBlockAndUpdate(ground.offset(0, 0, 3), ModBlocks.GEODE_CRUSHER.get().defaultBlockState());
                int slot = 0;
                player.getInventory().clearContent();
                for (var item : List.of(ModItems.COMMON_GEODE, ModItems.RARE_GEODE, ModItems.EPIC_GEODE, ModItems.LEGENDARY_GEODE, ModItems.OPENED_COMMON_GEODE, ModItems.OPENED_RARE_GEODE, ModItems.OPENED_EPIC_GEODE, ModItems.OPENED_LEGENDARY_GEODE)) player.getInventory().setItem(slot++, new ItemStack(item.get()));
                look(player, 0.5, 2, -3.5, 25);
            }
            case "totem" -> {
                for (BlockPos at : BlockPos.betweenClosed(ground.offset(-3, -1, -1), ground.offset(3, -1, 5))) {
                    level.setBlockAndUpdate(at, ModBlocks.FERTILE_SOIL.get().defaultBlockState());
                    level.setBlockAndUpdate(at.above(), ModBlocks.EGGPLANT_CROP.get().defaultBlockState());
                }
                level.setBlockAndUpdate(ground.offset(0, -1, 2), Blocks.SMOOTH_STONE.defaultBlockState());
                level.removeBlock(ground.offset(0, 0, 2), false);
                put(player, ground.offset(0, 0, 2), ModBlocks.FERTILITY_TOTEM.get());
                look(player, 0.5, 2.5, -5, 22);
            }
            case "corruption" -> {
                for (BlockPos at : BlockPos.betweenClosed(ground.offset(-8, -1, -2), ground.offset(8, -1, 9))) if (at.distSqr(ground.offset(0, -1, 4)) < 40) level.setBlockAndUpdate(at, ModBlocks.CORRUPTED_BLOCK.get().defaultBlockState());
                put(player, ground.offset(0, 0, 2), ModBlocks.PURIFICATION_TABLE.get());
                look(player, 0.5, 2.2, -2, 28);
            }
            case "purify", "cracker", "crusher" -> {
                // each at a place of its own: the client still knows the block of the scene before
                BlockPos at = ground.offset(name.length() - 6, 0, name.equals("cracker") ? 1 : name.equals("crusher") ? 2 : 3);
                Block block = name.equals("purify") ? ModBlocks.PURIFICATION_TABLE.get() : name.equals("cracker") ? ModBlocks.GEODE_CRACKER.get() : ModBlocks.GEODE_CRUSHER.get();
                put(player, at, block);
                look(player, 0.5, 1, -1.5, 20);
                if (level.getBlockEntity(at) instanceof net.mew.repalamod.content.cave.GeodeCrusherEntity crusher) {
                    crusher.items.setStackInSlot(0, new ItemStack(ModItems.RARE_GEODE.get(), 12));
                    crusher.items.setStackInSlot(net.mew.repalamod.content.cave.GeodeCrusherEntity.FUEL, new ItemStack(ModItems.GOLD_MIXED_COAL.get(), 3));
                } else if (level.getBlockEntity(at) instanceof net.mew.repalamod.content.cave.GeodeCrackerEntity cracker) {
                    cracker.items.setStackInSlot(0, new ItemStack(ModItems.LEGENDARY_GEODE.get()));
                }
                if (name.equals("purify")) player.getInventory().add(new ItemStack(ModItems.PERFECT_PURIFITE.get(), 20));
                level.getBlockState(at).use(level, player, InteractionHand.MAIN_HAND, new BlockHitResult(at.getCenter(), Direction.NORTH, at, false));
            }
            case "sets" -> {
                for (int i = 0; i < 12; i++) {
                    var kind = net.mew.repalamod.content.boss.BossKind.GUARDIANS.get(i / 3);
                    var tier = net.mew.repalamod.content.armor.GuardianGear.Tier.values()[i % 3];
                    var stand = new net.minecraft.world.entity.decoration.ArmorStand(level, ground.getX() + 0.5 + (i / 3 - 1.5) * 3.4 + (i % 3 - 1), ground.getY() + (i % 3) * 0.0, ground.getZ() + 1.5 + (i % 3) * 0.6);
                    stand.setShowArms(true);
                    stand.setYRot(180);
                    for (String piece : net.mew.repalamod.content.armor.GuardianGear.PIECES) {
                        ItemStack stack = new ItemStack(net.mew.repalamod.content.armor.GuardianGear.get(kind, tier, piece));
                        stand.setItemSlot(net.minecraft.world.entity.LivingEntity.getEquipmentSlotForItem(stack), stack);
                    }
                    level.addFreshEntity(stand);
                }
                look(player, 0.5, 0.6, -4.5, 4);
            }
            case "overlay" -> {
                for (int i = 0; i < 12; i++) level.setBlockAndUpdate(ground.offset(i % 6 - 3, i / 6, 3), Blocks.BARREL.defaultBlockState());
                look(player, 0.5, 1, -2.5, 15);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RED_UNCLAIM_FINDER.get()));
            }
            case "stains" -> {
                look(player, 0.5, 0, 0.5, 10);
                player.getInventory().clearContent();
                net.mew.repalamod.content.corruption.Corruption.stain(player, true);
            }
            case "finder", "guard" -> {
                BlockPos top = ground.offset(0, 4, 60);
                if (name.equals("finder")) {
                    for (int floor = 1; floor <= 3; floor++) for (BlockPos pos : BlockPos.betweenClosed(top.offset(-floor, -floor, -floor), top.offset(floor, -floor, floor))) level.setBlock(pos, net.mew.repalamod.registry.ModBlocks.EMPOWERED_QUARTZ.get().defaultBlockState(), 2);
                    for (BlockPos pos : BlockPos.betweenClosed(top.offset(-12, -4, -14), top.offset(12, -4, 12))) level.setBlock(pos, net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                    level.setBlock(top, net.mew.repalamod.registry.ModBlocks.HOME_FINDER.get().defaultBlockState().setValue(net.mew.repalamod.content.finder.HomeFinderBlock.MODE, net.mew.repalamod.content.finder.HomeFinderBlock.Mode.SEARCHING), 2);
                    net.mew.repalamod.content.finder.HomeGuardEntity.show(level, top.offset(-3, -3, -7), "FuzeIII");
                }
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.mew.repalamod.registry.ModItems.HOUSING_STONE.get()));
                if (name.equals("finder")) player.teleportTo(level, top.getX() + 0.5, top.getY() + 1, top.getZ() - 11.5, 0, 18);
                else player.teleportTo(level, top.getX() - 2.5, top.getY() - 3, top.getZ() - 10.5, 0, 5);
            }
            case "hall", "way", "halls" -> {
                var site = net.mew.repalamod.content.expedition.Site.of(ground.offset(0, 0, 150), net.mew.repalamod.content.boss.BossKind.MANELIOS, 2, 3);
                if (name.equals("hall")) site.build(level);
                var way = site.ways().get(0);
                var eye = way.from().floor().relative(way.side(), way.from().half() - 1).getCenter();
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                if (name.equals("way")) player.teleportTo(level, eye.x, eye.y + 0.6, eye.z, way.side().toYRot(), 12);
                else player.teleportTo(level, site.first().floor().getX() + 34, site.first().floor().getY() + 42, site.first().floor().getZ() + 34, 135, 42);
            }
            case "stable" -> {
                put(player, ground.offset(0, 0, 1), ModBlocks.BARN_MANAGER.get());
                look(player, 0.5, 0.3, -0.6, 40);
            }
            default -> {}
        }
    }

    private static void put(ServerPlayer player, BlockPos pos, Block block) {
        block.asItem().useOn(new net.minecraft.world.item.context.UseOnContext(player.level(), player, InteractionHand.MAIN_HAND, new ItemStack(block), new BlockHitResult(pos.below().getCenter().add(0, 0.5, 0), Direction.UP, pos.below(), false)));
    }

    private static void look(ServerPlayer player, double x, double y, double z, float down) {
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(player.serverLevel(), ground.getX() + x, ground.getY() + y, ground.getZ() + z, 0, down);
    }
}
