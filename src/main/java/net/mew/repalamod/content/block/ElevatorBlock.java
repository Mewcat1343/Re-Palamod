package net.mew.repalamod.content.block;

import net.mew.repalamod.RepalamodMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Jumping on it leads to the next one above, sneaking to the next one below. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public class ElevatorBlock extends Block {
    public static final int RANGE = 48;
    private static final Set<UUID> SNEAKING = new HashSet<>();

    public ElevatorBlock(Properties properties) {
        super(properties);
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) ride(player, 1);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (!player.isShiftKeyDown()) SNEAKING.remove(player.getUUID());
        else if (SNEAKING.add(player.getUUID()) && player.onGround()) ride(player, -1);
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        SNEAKING.remove(event.getEntity().getUUID());
    }

    /** False when there is no elevator under the feet, or none to go to. */
    public static boolean ride(ServerPlayer player, int way) {
        ServerLevel level = player.serverLevel();
        BlockPos from = player.getOnPos();
        // in the air by one jump already, for the server
        for (int i = 0; i < 2 && !(level.getBlockState(from).getBlock() instanceof ElevatorBlock); i++) from = from.below();
        if (!(level.getBlockState(from).getBlock() instanceof ElevatorBlock) || player.getY() - from.getY() > 2.4 || player.isPassenger() || player.isSpectator()) return false;
        for (int i = 2; i <= RANGE; i++) {
            BlockPos to = from.above(i * way);
            if (level.isOutsideBuildHeight(to)) return false;
            if (!(level.getBlockState(to).getBlock() instanceof ElevatorBlock)) continue;
            if (!free(level, to.above()) || !free(level, to.above(2))) return false;
            level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1, player.getZ(), 16, 0.3, 0.6, 0.3, 0.1);
            player.teleportTo(player.getX(), to.getY() + 1, player.getZ());
            player.setDeltaMovement(0, 0, 0);
            player.resetFallDistance();
            level.playSound(null, to, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.5F, way > 0 ? 1.4F : 0.9F);
            return true;
        }
        return false;
    }

    private static boolean free(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getCollisionShape(level, pos).isEmpty();
    }
}
