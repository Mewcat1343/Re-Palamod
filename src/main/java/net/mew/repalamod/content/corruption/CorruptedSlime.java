package net.mew.repalamod.content.corruption;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** Splits like any slime. */
public class CorruptedSlime extends Slime implements CorruptedMonster {
    public CorruptedSlime(EntityType<? extends CorruptedSlime> type, Level level) {
        super(type, level);
    }

    public static boolean canSpawn(EntityType<? extends Mob> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return level.getDifficulty() != Difficulty.PEACEFUL && (reason == MobSpawnType.SPAWNER || Monster.isDarkEnoughToSpawn(level, pos, random)) && checkMobSpawnRules(type, level, reason, pos, random);
    }

    @Override
    protected ParticleOptions getParticleType() {
        return ParticleTypes.WITCH;
    }

    /** Even the small ones hurt. */
    @Override
    protected boolean isDealsDamage() {
        return isEffectiveAi();
    }
}
