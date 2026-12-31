package net.mew.repalamod.content.corruption;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.network.PacketDistributor;

/** Views of the corruption event for the pictures. */
public final class CorruptionPhotos {
    private CorruptionPhotos() {}

    public static void show(ServerPlayer player, BlockPos ground, String view) {
        ServerLevel level = player.serverLevel();
        BlockPos at = ground.offset(0, 0, 140).atY(level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, ground.getX(), ground.getZ() + 140));
        level.setDayTime(view.equals("full") ? 14_000 : 13_200);
        if (view.equals("alert")) {
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-13, -3, -13), at.offset(13, 16, 13))) level.setBlock(pos, (pos.getY() < at.getY() ? net.minecraft.world.level.block.Blocks.GRASS_BLOCK : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(), 2);
            Profiles.change(player.server, Toggle.CORRUPTION, true);
        }
        player.teleportTo(level, at.getX() + 0.5, at.getY() + 0.3, at.getZ() - 5.5, 0, 6);
        Corruption.add(player, -Corruption.FULL);
        Corruption.add(player, view.equals("full") ? 100 : view.equals("alert") ? 0 : 35);
        RepalamodMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), new Corruption.Shown((int) Corruption.of(player)));
        level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(at).inflate(20)).forEach(Mob::discard);
        if (view.equals("boss")) add(level, ModEntities.BOSSES.get(BossKind.VORAGOS).get().create(level), at);
        if (!view.equals("mobs")) return;
        for (int i = 0; i < 5; i++) {
            Mob mob = (i == 2 ? ModEntities.CORRUPTED_SLIME : i % 2 == 0 ? ModEntities.CORRUPTED_ZOMBIE : ModEntities.CORRUPTED_SKELETON).get().create(level);
            if (mob instanceof CorruptedSlime slime) slime.setSize(3, true);
            if (mob instanceof CorruptedSkeleton) mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            add(level, mob, at.offset((i - 2) * 2, 0, 0));
        }
    }

    private static void add(ServerLevel level, Mob mob, BlockPos at) {
        mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
        mob.setYHeadRot(180);
        mob.setYBodyRot(180);
        mob.setNoAi(true);
        level.addFreshEntity(mob);
    }
}
