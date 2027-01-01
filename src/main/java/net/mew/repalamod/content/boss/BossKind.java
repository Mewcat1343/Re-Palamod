package net.mew.repalamod.content.boss;

import net.mew.repalamod.content.job.Job;
import net.minecraft.world.BossEvent.BossBarColor;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/** The guardians of the four dungeons, one for each job. Those of the miner, the farmer and the hunter have the bodies of the job bosses of Paladium Bedrock. */
public enum BossKind {
    MANELIOS(350, 9), NIMBRIA(300, 8), TALIKUS(400, 8), VITALYS(350, 10);

    /** Those of the dungeons. */
    public static final List<BossKind> GUARDIANS = List.of(MANELIOS, NIMBRIA, TALIKUS, VITALYS);

    public final double health, damage;

    BossKind(double health, double damage) {
        this.health = health;
        this.damage = damage;
    }

    /** The one whose dungeon this is. */
    public Job job() {
        return switch (this) {
            case NIMBRIA -> Job.MINER;
            case TALIKUS -> Job.FARMER;
            case VITALYS -> Job.HUNTER;
            case MANELIOS -> Job.ALCHEMIST;
        };
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
