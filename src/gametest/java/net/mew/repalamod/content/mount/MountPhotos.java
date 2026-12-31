package net.mew.repalamod.content.mount;

import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Pictures of the mounts, of the elephant and of the stable. */
public final class MountPhotos {
    private static BlockPos ground;

    private MountPhotos() {}

    private static MountData grown(MountKind kind, int level, String name) {
        MountData data = MountData.wild(kind);
        data.gain(MountData.step(level) + 3);
        data.name = name;
        data.tame = true;
        return data;
    }

    private static void show(ServerLevel level, Mob mob, double x, double z, float yaw) {
        mob.moveTo(ground.getX() + x, ground.getY(), ground.getZ() + z, yaw, 0);
        mob.setYBodyRot(yaw);
        mob.setYHeadRot(yaw);
        mob.setNoAi(true);
        level.addFreshEntity(mob);
    }

    public static void scene(ServerPlayer player, String name) {
        ServerLevel level = player.serverLevel();
        if (ground == null) {
            ground = new BlockPos(player.getBlockX(), 215, player.getBlockZ());
            for (BlockPos at : BlockPos.betweenClosed(ground.offset(-14, -1, -14), ground.offset(14, -1, 14))) level.setBlockAndUpdate(at, Blocks.GRASS_BLOCK.defaultBlockState());
        }
        if (name.equals("wild")) {
            int i = 0;
            for (MountKind kind : MountKind.values()) show(level, ModEntities.MOUNTS.get(kind).get().create(level), -7 + 4.5 * i++, 3, 215);
            ElephantEntity elephant = ModEntities.ELEPHANT.get().create(level), child = ModEntities.ELEPHANT.get().create(level);
            child.setBaby(true);
            show(level, elephant, 8, 5, 145);
            show(level, child, 6, 0, 140);
            player.teleportTo(level, ground.getX() + 0.5, ground.getY() + 2, ground.getZ() - 8.5, 0, 8);
        }
        if (name.equals("barn")) {
            for (Mob mob : level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(ground).inflate(20))) mob.discard();
            for (BlockPos at : BlockPos.betweenClosed(ground.offset(-3, 0, -3), ground.offset(3, 0, 3))) {
                boolean ring = Math.abs(at.getX() - ground.getX()) == 3 || Math.abs(at.getZ() - ground.getZ()) == 3;
                level.setBlockAndUpdate(at, ring ? ModBlocks.BARN_FOUNDATION.get().defaultBlockState() : Blocks.HAY_BLOCK.defaultBlockState());
                if (ring) level.setBlockAndUpdate(at.above(), ModBlocks.BARN_FENCE.get().defaultBlockState());
            }
            for (BlockPos at : BlockPos.betweenClosed(ground.offset(-3, 1, -3), ground.offset(3, 1, 3))) level.getBlockState(at).updateNeighbourShapes(level, at, 3);
            level.setBlockAndUpdate(ground.offset(0, 1, 2), ModBlocks.BARN_MANAGER.get().defaultBlockState().setValue(BarnBlock.FACING, Direction.NORTH));
            level.setBlockAndUpdate(ground.offset(-2, 1, 2), ModBlocks.BARN_INCUBATOR.get().defaultBlockState());
            BarnBlock.Entity stable = (BarnBlock.Entity) level.getBlockEntity(ground.offset(0, 1, 2));
            stable.fit(BarnBlock.plan(level, stable.getBlockPos()));
            stable.mounts().add(grown(MountKind.RAVIROK, 12, "Icare"));
            stable.mounts().add(grown(MountKind.TEDAROK, 61, ""));
            stable.mounts().add(grown(MountKind.DANCAROK, 34, "Roc"));
            stable.mounts().get(1).health = 60;
            stable.mounts().get(1).care = 2000;
            stable.mounts().get(1).food = 3100;
            stable.fit(BarnBlock.plan(level, stable.getBlockPos()));
            player.teleportTo(level, ground.getX() + 0.5, ground.getY() + 2.5, ground.getZ() - 5.5, 0, 28);
        }
        if (name.equals("stable")) {
            Mounts.equip(player, grown(MountKind.DANCAROK, 42, "Goliath"));
            Mounts.items(player).setItem(Mounts.HORN, new ItemStack(ModItems.PALADIUM_HORN.get()));
            Mounts.items(player).setItem(3, new ItemStack(Items.DIAMOND, 12));
            BlockPos manager = ground.offset(0, 1, 2);
            player.teleportTo(level, ground.getX() + 0.5, ground.getY() + 1, ground.getZ() + 0.5, 0, 28);
            level.getBlockState(manager).use(level, player, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(manager.getCenter(), Direction.NORTH, manager, false));
        }
        if (name.equals("bags")) {
            player.closeContainer();
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            player.teleportTo(level, ground.getX() - 8.5, ground.getY(), ground.getZ() - 8.5, 0, 20);
            Mounts.summon(player);
            Mounts.answer(player, new Mounts.Ask(Mounts.Action.INVENTORY, "", 0, BlockPos.ZERO));
            return;
        }
        if (name.equals("dig")) {
            player.closeContainer();
            for (BlockPos at : BlockPos.betweenClosed(ground.offset(-13, 0, -6), ground.offset(-4, 6, 2))) level.setBlockAndUpdate(at, Blocks.STONE.defaultBlockState());
            player.startRiding(Mounts.out(player), true);
            Mounts.out(player).digs(true);
            return;
        }
        if (name.equals("fly")) {
            player.closeContainer();
            Mounts.dismiss(player);
            Mounts.release(player);
            Mounts.equip(player, grown(MountKind.RAVIROK, 30, "Icare"));
            player.teleportTo(level, ground.getX() + 6.5, ground.getY(), ground.getZ() - 8.5, 0, 20);
            Mounts.summon(player);
            player.startRiding(Mounts.out(player), true);
            return;
        }
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
    }
}
