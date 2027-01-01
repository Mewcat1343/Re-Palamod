package net.mew.repalamod.content.travel;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.expedition.Expeditions;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/** The journeys started by a command: some seconds without moving, being hurt or fighting. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Travel {
    public static final int SECONDS = 5;

    public record Place(ServerLevel level, Vec3 pos, float turn) {
        /** Null when the place cannot be entered any more. */
        @Nullable
        public static Place at(ServerPlayer player, @Nullable GlobalPos pos) {
            ServerLevel level = pos == null ? null : player.server.getLevel(pos.dimension());
            if (level == null) return null;
            Vec3 feet = Vec3.atBottomCenterOf(pos.pos());
            level.getChunk(pos.pos());
            return level.noCollision(player, player.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(feet)) ? new Place(level, feet, player.getYRot()) : null;
        }

        public static Place spawn(ServerPlayer player) {
            ServerLevel level = player.server.overworld();
            Place place = at(player, GlobalPos.of(level.dimension(), level.getSharedSpawnPos()));
            return place != null ? place : new Place(level, Vec3.atBottomCenterOf(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, level.getSharedSpawnPos())), player.getYRot());
        }
    }

    private static final class Trip {
        private final Vec3 start;
        private final ServerLevel level;
        private final Supplier<Place> to;
        private int left;

        private Trip(ServerPlayer player, int ticks, Supplier<Place> to) {
            this.left = ticks;
            this.start = player.position();
            this.level = player.serverLevel();
            this.to = to;
        }
    }

    private static final Map<UUID, Trip> TRIPS = new HashMap<>();

    private Travel() {}

    /** False, and says why, for those who may not leave. */
    public static boolean mayLeave(ServerPlayer player) {
        if (Combat.holds(player)) return false;
        if (Expeditions.of(player) == null) return true;
        say(player, false, "travel.repalamod.expedition");
        return false;
    }

    /** The place is asked for at the end of the wait: it may have moved, or be gone. */
    public static boolean start(ServerPlayer player, Supplier<Place> to) {
        return start(player, SECONDS * 20, to);
    }

    public static boolean start(ServerPlayer player, int ticks, Supplier<Place> to) {
        if (!mayLeave(player)) return false;
        TRIPS.put(player.getUUID(), new Trip(player, ticks, to));
        say(player, true, "travel.repalamod.wait", ticks % 20 == 0 ? String.valueOf(ticks / 20) : String.valueOf(ticks / 20.0F));
        return true;
    }

    static void say(ServerPlayer player, boolean good, String key, Object... values) {
        player.sendSystemMessage(Component.translatable(key, values).withStyle(good ? ChatFormatting.GREEN : ChatFormatting.RED));
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !TRIPS.isEmpty()) tick(event.getServer());
    }

    static void tick(MinecraftServer server) {
        for (UUID id : java.util.List.copyOf(TRIPS.keySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            Trip trip = TRIPS.get(id);
            if (player == null || !player.isAlive()) {
                TRIPS.remove(id);
            } else if (player.serverLevel() != trip.level || player.position().distanceToSqr(trip.start) > 0.5D || Combat.fights(player)) {
                cancel(player);
            } else if (--trip.left <= 0) {
                TRIPS.remove(id);
                arrive(player, trip.to.get());
            }
        }
    }

    private static void arrive(ServerPlayer player, @Nullable Place place) {
        if (place == null) {
            say(player, false, "travel.repalamod.blocked");
            return;
        }
        player.stopRiding();
        player.teleportTo(place.level, place.pos.x, place.pos.y, place.pos.z, place.turn, player.getXRot());
        player.resetFallDistance();
        // a visit to somebody who flies, or a home whose floor is gone: nobody dies of it
        if (place.level.noCollision(player, player.getBoundingBox().expandTowards(0, -4, 0))) player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 300));
        place.level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6F, 1.2F);
    }

    private static void cancel(ServerPlayer player) {
        if (TRIPS.remove(player.getUUID()) != null) say(player, false, "travel.repalamod.cancelled");
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getAmount() > 0) cancel(player);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        TRIPS.clear();
    }
}
