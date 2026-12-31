package net.mew.repalamod.content.event;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Monsters that defend a place. Their ids are kept by the block they belong to. */
public final class Guards {
    private Guards() {}

    /** Set in a ring of four blocks from {@code radius}, each with a target. */
    public static void spawn(ServerLevel level, BlockPos middle, List<EntityType<? extends Mob>> kinds, int count, int radius, List<ServerPlayer> targets, Set<UUID> guards) {
        for (int i = 0; i < count; i++) {
            Mob mob = kinds.get(level.random.nextInt(kinds.size())).create(level);
            if (mob == null) continue;
            for (int attempt = 0; attempt < 12; attempt++) {
                double angle = level.random.nextDouble() * Math.PI * 2, distance = radius + level.random.nextInt(4);
                BlockPos place = middle.offset((int) Math.round(Math.cos(angle) * distance), 0, (int) Math.round(Math.sin(angle) * distance));
                int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, place.getX(), place.getZ());
                mob.moveTo(place.getX() + 0.5, Math.abs(ground - middle.getY()) <= 6 ? ground : middle.getY(), place.getZ() + 0.5, level.random.nextFloat() * 360, 0);
                if (level.noCollision(mob)) break;
            }
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null, null);
            if (mob instanceof Raider raider) raider.setCanJoinRaid(false);
            // no rider: it would not be counted
            List.copyOf(mob.getPassengers()).forEach(Entity::discard);
            mob.setPersistenceRequired();
            level.addFreshEntity(mob);
            if (!targets.isEmpty()) mob.setTarget(targets.get(level.random.nextInt(targets.size())));
            level.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY() + 1, mob.getZ(), 12, 0.3, 0.6, 0.3, 0.02);
            guards.add(mob.getUUID());
        }
    }

    /** Forgets the dead ones and those that went too far. */
    public static void count(ServerLevel level, BlockPos middle, Set<UUID> guards) {
        guards.removeIf(id -> !(level.getEntity(id) instanceof Mob mob) || !mob.isAlive() || Math.hypot(mob.getX() - middle.getX() - 0.5, mob.getZ() - middle.getZ() - 0.5) > 48);
    }

    public static void reveal(ServerLevel level, Set<UUID> guards) {
        for (UUID id : guards) if (level.getEntity(id) instanceof Mob mob) mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false));
    }

    public static void dismiss(ServerLevel level, Set<UUID> guards) {
        for (UUID id : guards) if (level.getEntity(id) instanceof Mob mob) mob.discard();
        guards.clear();
    }
}
