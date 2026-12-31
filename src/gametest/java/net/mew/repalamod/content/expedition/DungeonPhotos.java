package net.mew.repalamod.content.expedition;

import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.content.boss.BossPropEntity;
import net.mew.repalamod.content.boss.GuardianBossEntity;
import net.mew.repalamod.content.dungeon.JarBlock;
import net.mew.repalamod.registry.DecorBlocks;
import net.mew.repalamod.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Those who live in the dungeons, lined up for a photo. */
public final class DungeonPhotos {
    private static BlockPos floor;

    private DungeonPhotos() {}

    public static void scene(ServerPlayer player, String name) {
        ServerLevel level = player.serverLevel().getServer().overworld();
        if (floor == null) floor = new BlockPos(player.getBlockX() & ~15, 200, (player.getBlockZ() & ~15) + 48);
        for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-14, 0, -10), floor.offset(14, 9, 12))) level.setBlock(pos, (pos.getY() == 200 || pos.getZ() == floor.getZ() - 10 ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState(), 2);
        level.getEntities((Entity) null, new AABB(floor).inflate(40), entity -> !(entity instanceof ServerPlayer)).forEach(Entity::discard);
        List<BossKind> guardians = List.of(BossKind.NIMBRIA, BossKind.TALIKUS, BossKind.VITALYS);
        double back = 5;
        switch (name) {
            case "gestures", "powers" -> {
                for (int i = 0; i < 3; i++) {
                    for (int dark = 0; dark < (name.equals("gestures") ? 2 : 1); dark++) {
                        GuardianBossEntity boss = ModEntities.BOSSES.get(guardians.get(i)).get().create(level);
                        if (dark == 1) boss.darken();
                        put(level, boss, floor, name.equals("gestures") ? i * 6 - 7.5 + dark * 3 : i * 6 - 6, -4);
                        int gesture = name.equals("gestures") ? 100 : 101 + i % 2;
                        later(32, () -> level.broadcastEntityEvent(boss, (byte) gesture));
                    }
                }
                if (name.equals("powers")) {
                    for (int i = 0; i < 5; i++) {
                        double x = floor.getX() - 5 + i * 2.5;
                        later(46 - 8 * i, () -> BossPropEntity.show(level, BossPropEntity.Kind.DRILL, new Vec3(x, 201, floor.getZ() + 0.5), 0));
                    }
                    BossPropEntity.show(level, BossPropEntity.Kind.PLANT, new Vec3(floor.getX() + 3, 201, floor.getZ() - 1), 0);
                }
            }
            case "foes" -> {
                back = 11;
                for (int i = 0; i < 4; i++) for (DungeonFoe foe : DungeonFoe.values()) {
                    Mob mob = foe.type(BossKind.GUARDIANS.get(i)).create(level);
                    foe.prepare(mob, BossKind.GUARDIANS.get(i), i);
                    put(level, mob, floor.above(i), foe.ordinal() * 2.2 - 5.5, 3 - 2.5 * i);
                    for (int x = -14; x <= 14; x++) for (int z = 0; z < 3 && i > 0; z++) level.setBlock(floor.offset(x, i, (int) Math.floor(3 - 2.5 * i) - z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                }
            }
            default -> {
                int row = 0;
                for (String jar : List.of("dungeon_jar", "jar_dwarven", "jar_special")) {
                    for (int shape = 1; shape <= 6; shape++) level.setBlock(floor.offset(shape * 2 - 7, 1, 2 - 2 * row), DecorBlocks.get(jar).defaultBlockState().setValue(JarBlock.SHAPE, shape), 2);
                    row++;
                }
                for (int i = 0; i < 2; i++) {
                    DungeonMerchantEntity merchant = ModEntities.DUNGEON_MERCHANT.get().create(level);
                    merchant.name(i == 1);
                    put(level, merchant, floor, i * 6 - 3, -5);
                }
                back = 6;
            }
        }
        player.teleportTo(level, floor.getX() + 0.5, name.equals("foes") ? 205 : 202, floor.getZ() + back, 180, 10);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
    }

    /** In front of a chest that opens. */
    public static void win(ServerPlayer player, ExpeditionRun run) {
        for (int i = 0; i < 50; i++) run.tick();
        run.end(true);
        BlockPos chest = run.hall.chests().keySet().iterator().next();
        player.teleportTo(player.serverLevel(), chest.getX() - 2.5, chest.getY(), chest.getZ() + 1.8, -115, 18);
        later(25, () -> player.serverLevel().blockEvent(chest, player.serverLevel().getBlockState(chest).getBlock(), 1, 1));
    }

    /** Once the client knows those it is about. */
    private static void later(int ticks, Runnable task) {
        int[] left = {ticks};
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ServerTickEvent event) -> {
            if (event.phase == net.minecraftforge.event.TickEvent.Phase.END && --left[0] == 0) task.run();
        });
    }

    private static void put(ServerLevel level, Mob mob, BlockPos floor, double x, double z) {
        mob.setNoAi(true);
        mob.moveTo(floor.getX() + 0.5 + x, floor.getY() + 1, floor.getZ() + 0.5 + z, 0, 0);
        mob.setYHeadRot(0);
        mob.yBodyRot = 0;
        level.addFreshEntity(mob);
    }

    /** For the scenario of the two players. */
    public static void leave(ServerPlayer player) {
        ExpeditionRun run = Expeditions.of(player);
        if (run != null) run.forget(player);
    }
}
