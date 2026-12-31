package net.mew.repalamod.content.boss;

import net.mew.repalamod.content.job.Job;
import net.minecraft.world.BossEvent.BossBarColor;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/** The guardians of the four dungeons, one for each job, and the one of the corruption. Those of the miner, the farmer and the hunter have the bodies of the job bosses of Paladium Bedrock. */
public enum BossKind {
    MANELIOS(350, 9, BossBarColor.BLUE), NIMBRIA(300, 8, BossBarColor.PURPLE), TALIKUS(400, 8, BossBarColor.GREEN), VITALYS(350, 10, BossBarColor.RED),
    /** The lord of the corrupted land, called only there. Stronger than the four others. */
    VORAGOS(550, 12, BossBarColor.PINK);

    /** Those of the dungeons. */
    public static final List<BossKind> GUARDIANS = List.of(MANELIOS, NIMBRIA, TALIKUS, VITALYS);

    public final double health, damage;
    public final BossBarColor bar;

    BossKind(double health, double damage, BossBarColor bar) {
        this.health = health;
        this.damage = damage;
        this.bar = bar;
    }

    /** The one whose dungeon this is, null for Voragos. */
    @Nullable
    public Job job() {
        return switch (this) {
            case NIMBRIA -> Job.MINER;
            case TALIKUS -> Job.FARMER;
            case VITALYS -> Job.HUNTER;
            case MANELIOS -> Job.ALCHEMIST;
            case VORAGOS -> null;
        };
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
