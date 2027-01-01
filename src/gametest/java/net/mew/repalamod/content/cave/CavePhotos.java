package net.mew.repalamod.content.cave;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

import java.util.Locale;

/** Pictures of the caves of Fallendor, as the world makes them. */
public final class CavePhotos {
    private CavePhotos() {}

    public static void scene(ServerPlayer player, String name) {
        ServerLevel level = player.server.overworld();
        player.removeAllEffects();
        player.setGameMode(GameType.CREATIVE);
        Stratum wanted = name.equals("room") ? Stratum.STONE : name.equals("gear") ? Stratum.PLAINS : Stratum.valueOf(name.toUpperCase(Locale.ROOT));
        Cavern cavern = Cavern.nearest(level.getSeed(), BlockPos.ZERO, wanted);
        net.mew.repalamod.profile.Profiles.change(level.getServer(), net.mew.repalamod.profile.Toggle.FALLENDOR, true);
        BlockPos middle = cavern.middle();
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) level.getChunk((middle.getX() >> 4) + x, (middle.getZ() >> 4) + z);
        report(level, cavern);
        Direction look = cavern.rooms().get(0).side();
        BlockPos at = middle.relative(look.getOpposite(), 22).atY(wanted.floor + 9);
        if (name.equals("room")) at = middle.relative(look, cavern.rooms().get(0).edge() + 5).atY(cavern.rooms().get(0).floor() + 1);
        if (name.equals("gear")) {
            at = middle.above(3);
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-5, -1, -5), at.offset(5, 5, 5))) level.setBlockAndUpdate(pos, (pos.getY() < at.getY() ? net.minecraft.world.level.block.Blocks.SMOOTH_STONE : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState());
            int side = -3;
            for (Stratum suit : new Stratum[] {Stratum.TOXIC, Stratum.AQUATIC, Stratum.VOLCANIC}) {
                var stand = net.minecraft.world.entity.EntityType.ARMOR_STAND.create(level);
                for (int i = 0; i < suit.gear().size(); i++) stand.setItemSlot(EquipmentSlot.byTypeAndIndex(EquipmentSlot.Type.ARMOR, 3 - i), new ItemStack(suit.gear().get(i).get()));
                BlockPos foot = at.relative(look, 1).relative(look.getClockWise(), side);
                stand.moveTo(foot.getX() + 0.5, foot.getY(), foot.getZ() + 0.5, look.toYRot() + 150, 0);
                level.addFreshEntity(stand);
                side += 2;
            }
            BlockPos cracker = at.relative(look, 1).relative(look.getClockWise(), 3);
            level.setBlockAndUpdate(cracker, net.mew.repalamod.registry.ModBlocks.GEODE_CRACKER.get().defaultBlockState());
            level.setBlockAndUpdate(cracker.relative(look.getCounterClockWise(), 6).relative(look.getOpposite(), 1), net.mew.repalamod.registry.ModBlocks.CAVE_CHEST.get().defaultBlockState());
            int n = 0;
            for (var geode : java.util.List.of(net.mew.repalamod.registry.ModBlocks.COMMON_GEODE, net.mew.repalamod.registry.ModBlocks.RARE_GEODE, net.mew.repalamod.registry.ModBlocks.EPIC_GEODE, net.mew.repalamod.registry.ModBlocks.LEGENDARY_GEODE))
                level.setBlockAndUpdate(at.relative(look, 3).relative(look.getClockWise(), n++ * 2 - 3), geode.get().defaultBlockState());
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200));
            at = at.relative(look.getOpposite(), 3).above();
        }
        player.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, look.toYRot(), name.equals("room") ? 10 : 12);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
    }

    /** What a miner would find in it, for the log. */
    private static void report(ServerLevel level, Cavern cavern) {
        java.util.Map<String, Integer> found = new java.util.TreeMap<>();
        int air = 0, own = 0;
        for (BlockPos pos : BlockPos.betweenClosed(cavern.x - 64, cavern.bottom(), cavern.z - 64, cavern.x + 64, cavern.top(), cavern.z + 64)) {
            if (Stratum.of(level.getBiome(pos)) == cavern.stratum) own++;
            var state = level.getBlockState(pos);
            if (state.isAir()) air++;
            String id = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(state.getBlock()).getPath();
            if (cavern.way(pos.getX(), pos.getZ()) < 1.1 && (id.endsWith("_ore") || id.endsWith("geode") || id.equals("xp_bush") || id.equals("cave_chest"))) found.merge(id, 1, Integer::sum);
        }
        net.mew.repalamod.RepalamodMod.LOGGER.info("PROBE v4 cavern {} radius {} air {} biome {} {}", cavern.stratum, cavern.radius, air, own, found);
    }
}
