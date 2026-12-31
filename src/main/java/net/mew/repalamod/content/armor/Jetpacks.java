package net.mew.repalamod.content.armor;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** The client says when the jump key is held; the server burns the fuel, forgets the fall and shows the smoke. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Jetpacks {
    private static final double THRUST = 0.12D, MAX_RISE = 0.42D, STEER = 0.03D;
    private static final Set<UUID> THRUSTING = new HashSet<>();

    public record Thrust(boolean on) {
        Thrust(FriendlyByteBuf buffer) {
            this(buffer.readBoolean());
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeBoolean(on);
        }
    }

    private Jetpacks() {}

    public static void registerPacket() {
        RepalamodMod.addNetworkMessage(Thrust.class, Thrust::write, Thrust::new, (message, context) -> {
            context.get().enqueueWork(() -> {
                ServerPlayer player = context.get().getSender();
                if (player == null) return;
                if (message.on) THRUSTING.add(player.getUUID());
                else stop(player);
            });
            context.get().setPacketHandled(true);
        });
    }

    public static boolean canFly(Player player) {
        ItemStack pack = player.getItemBySlot(EquipmentSlot.CHEST);
        return pack.getItem() instanceof JetpackItem && JetpackItem.fuel(pack) > 0 && Profiles.of(player.level()).is(Toggle.LEGENDARY_GEAR)
                && !player.isPassenger() && !player.getAbilities().flying && !player.isInWater() && !player.isSpectator();
    }

    /** Called by the client for its own player. */
    public static void push(Player player) {
        Vec3 motion = player.getDeltaMovement(), look = player.getLookAngle();
        double forward = player.zza > 0.0F ? STEER : 0.0D;
        player.setDeltaMovement(motion.x + look.x * forward, Math.min(MAX_RISE, motion.y + THRUST), motion.z + look.z * forward);
    }

    /** While it flies, the server must not take the player for a cheater. The client is not told: it cannot start to fly. */
    private static void stop(ServerPlayer player) {
        if (THRUSTING.remove(player.getUUID()) && !player.isCreative() && !player.isSpectator()) player.getAbilities().mayfly = false;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || !THRUSTING.contains(player.getUUID())) return;
        if (!canFly(player)) {
            stop(player);
            return;
        }
        player.getAbilities().mayfly = true;
        player.resetFallDistance();
        ItemStack pack = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!player.isCreative()) JetpackItem.setFuel(pack, JetpackItem.fuel(pack) - 1);
        Vec3 back = Vec3.directionFromRotation(0.0F, player.yBodyRot).scale(-0.35D);
        player.serverLevel().sendParticles(ParticleTypes.FLAME, player.getX() + back.x, player.getY() + 0.7D, player.getZ() + back.z, 2, 0.08D, 0.05D, 0.08D, 0.02D);
        player.serverLevel().sendParticles(ParticleTypes.SMOKE, player.getX() + back.x, player.getY() + 0.5D, player.getZ() + back.z, 2, 0.1D, 0.1D, 0.1D, 0.01D);
        if (player.tickCount % 4 == 0) player.level().playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.25F, 0.5F);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) stop(player);
    }

    /** For the tests. */
    public static void start(ServerPlayer player) {
        THRUSTING.add(player.getUUID());
    }
}
