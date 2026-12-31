package net.mew.repalamod.content.travel;

import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

/**
 * A land entered through a gate: the same place on the map, with a gate over there to come back.
 *
 * @param back where the player came from is kept under this name
 */
public record GateWorld(ResourceKey<Level> key, String back, Toggle toggle, Supplier<? extends Block> gate, BlockState edge, BlockState floor, BlockState lamp, String welcome) {
    public boolean is(Level level) {
        return level.dimension() == key;
    }

    /** True when the player went there or came back. */
    public boolean travel(ServerPlayer player, BlockPos gatePos) {
        if (Combat.holds(player)) return false;
        if (is(player.level())) {
            back(player);
            return true;
        }
        ServerLevel land = player.server.getLevel(key);
        if (!Profiles.server().is(toggle) || land == null) {
            player.displayClientMessage(Component.translatable("message.repalamod.disabled"), true);
            return false;
        }
        GlobalPos from = GlobalPos.of(player.level().dimension(), player.blockPosition());
        GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, from).result().ifPresent(tag -> {
            CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
            kept.put(back, tag);
            player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
        });
        BlockPos station = station(land, gatePos);
        go(player, land, new Vec3(station.getX() + 0.5, station.getY(), station.getZ() + 1.5));
        player.displayClientMessage(Component.translatable(welcome).withStyle(ChatFormatting.GOLD), true);
        return true;
    }

    /** Where the player came from; the beginning of the world when that is not known. */
    private void back(ServerPlayer player) {
        GlobalPos from = GlobalPos.CODEC.parse(NbtOps.INSTANCE, player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).get(back)).result().orElse(null);
        ServerLevel level = from == null ? null : player.server.getLevel(from.dimension());
        if (level == null || is(level)) {
            level = player.server.overworld();
            from = GlobalPos.of(level.dimension(), level.getSharedSpawnPos());
        }
        BlockPos pos = from.pos();
        boolean free = level.noCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(Vec3.atBottomCenterOf(pos)));
        go(player, level, free ? Vec3.atBottomCenterOf(pos) : surface(level, pos));
    }

    private static void go(ServerPlayer player, ServerLevel level, Vec3 place) {
        player.stopRiding();
        player.teleportTo(level, place.x, place.y, place.z, player.getYRot(), 0);
        player.resetFallDistance();
        level.playSound(null, player.blockPosition(), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.25F, 1.4F);
    }

    public static Vec3 surface(ServerLevel level, BlockPos pos) {
        level.getChunk(pos);
        return Vec3.atBottomCenterOf(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos));
    }

    /** The gate over there, at the same place on the map. The first traveller finds a small platform made for it. */
    public BlockPos station(ServerLevel land, BlockPos from) {
        land.getChunk(from);
        for (BlockPos pos : BlockPos.betweenClosed(from.atY(land.getMinBuildHeight()), from.atY(land.getMaxBuildHeight() - 1))) {
            if (land.getBlockState(pos).is(gate.get())) return pos.immutable();
        }
        BlockPos top = land.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, from);
        while (top.getY() > land.getMinBuildHeight() + 8 && soft(land.getBlockState(top.below()))) top = top.below();
        if (top.getY() > land.getMaxBuildHeight() - 8) top = top.atY(land.getMaxBuildHeight() - 8);
        for (BlockPos pos : BlockPos.betweenClosed(top.offset(-2, -1, -2), top.offset(2, 3, 2))) {
            boolean ground = pos.getY() < top.getY(), rim = Math.abs(pos.getX() - top.getX()) == 2 || Math.abs(pos.getZ() - top.getZ()) == 2;
            land.setBlock(pos, ground ? rim ? edge : floor : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        }
        for (int x : new int[] {-2, 2}) for (int z : new int[] {-2, 2}) land.setBlock(top.offset(x, 0, z), lamp, 3);
        land.setBlock(top, gate.get().defaultBlockState(), 3);
        return top;
    }

    private static boolean soft(BlockState state) {
        return state.isAir() || state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) || state.canBeReplaced() && state.getFluidState().isEmpty();
    }
}
