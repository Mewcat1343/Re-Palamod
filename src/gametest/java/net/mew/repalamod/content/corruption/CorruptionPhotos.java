package net.mew.repalamod.content.corruption;

import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;

/** Views of the corrupted land for the pictures. */
public final class CorruptionPhotos {
    private CorruptionPhotos() {}

    public static void show(ServerPlayer player, String view) {
        ServerLevel land = player.server.getLevel(CorruptedLand.KEY);
        if (view.equals("go")) {
            player.serverLevel().setBlockAndUpdate(player.blockPosition().north(2), ModBlocks.CORRUPTED_GATE.get().defaultBlockState());
            CorruptedLand.gate().travel(player, player.blockPosition().north(2));
            return;
        }
        if (view.equals("wait")) return;
        BlockPos feet = player.blockPosition();
        level(player, view.equals("full") ? 100 : view.equals("mobs") ? 45 : view.equals("boss") ? 30 : view.equals("ruin") ? 75 : 12);
        switch (view) {
            case "view" -> {
                BlockPos up = land.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, feet.offset(24, 0, 24)).above(14);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.teleportTo(land, up.getX(), up.getY(), up.getZ(), 135, 24);
            }
            case "mobs" -> {
                BlockPos at = clear(land, land.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, feet.offset(-20, 0, 20)));
                player.teleportTo(land, at.getX() + 0.5, at.getY() + 0.3, at.getZ() + 0.5, 0, 8);
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
                for (int i = 0; i < 5; i++) {
                    Mob mob = (i % 5 == 2 ? ModEntities.CORRUPTED_SLIME : i % 2 == 0 ? ModEntities.CORRUPTED_ZOMBIE : ModEntities.CORRUPTED_SKELETON).get().create(land);
                    if (mob instanceof CorruptedSlime slime) slime.setSize(3, true);
                    BlockPos stand = at.offset((i - 2) * 2, 0, 6);
                    mob.moveTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                    mob.setYHeadRot(180);
                    mob.setYBodyRot(180);
                    if (mob instanceof CorruptedSkeleton) mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                    mob.setNoAi(true);
                    land.addFreshEntity(mob);
                }
            }
            case "ruin" -> {
                BlockPos at = land.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, feet.offset(30, 0, 0));
                at = clear(land, at);
                CorruptedFeature.build(land, at, land.random);
                player.teleportTo(land, at.getX() + 0.5, at.getY() + 3, at.getZ() - 11, 0, 8);
            }
            case "boss" -> {
                BlockPos at = clear(land, land.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, feet.offset(0, 0, -40)));
                var boss = ModEntities.BOSSES.get(net.mew.repalamod.content.boss.BossKind.VORAGOS).get().create(land);
                boss.setNoAi(true);
                boss.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 200, 0);
                boss.setYHeadRot(190);
                boss.setYBodyRot(200);
                land.addFreshEntity(boss);
                player.teleportTo(land, at.getX() + 0.5, at.getY() + 0.8, at.getZ() - 5.5, 0, 0);
            }
            default -> { }
        }
    }

    /** An open space, so that nothing hides the subject. */
    private static BlockPos clear(ServerLevel land, BlockPos at) {
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-13, -4, -13), at.offset(13, 16, 13))) land.setBlock(pos, (pos.getY() < at.getY() ? ModBlocks.CORRUPTED_SOIL.get() : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(), 2);
        return at;
    }

    private static void level(ServerPlayer player, float level) {
        Corruption.add(player, -Corruption.FULL);
        Corruption.add(player, level);
        net.mew.repalamod.RepalamodMod.PACKET_HANDLER.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player), new Corruption.Shown((int) level));
    }
}
