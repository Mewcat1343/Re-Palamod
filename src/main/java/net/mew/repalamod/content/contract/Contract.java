package net.mew.repalamod.content.contract;

import net.mew.repalamod.content.job.Job;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Rate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Locale;
import java.util.function.Supplier;

/** The missions a parchment can hold. {@code what} is a block state, an entity type or nothing. */
public enum Contract {
    PALADIUM(Job.MINER, 8, "paladium"), TITANE(Job.MINER, 16, "titane"), AMETHYST(Job.MINER, 32, "amethyst"),
    DIAMOND(Job.MINER, 8, "diamond"), IRON(Job.MINER, 40, "iron"),
    COAL(Job.MINER, 48, "coal"), GOLD(Job.MINER, 16, "gold"), REDSTONE(Job.MINER, 16, "redstone"), LAPIS(Job.MINER, 12, "lapis"),
    CROPS(Job.FARMER, 96), BREEDING(Job.FARMER, 8), FISHING(Job.FARMER, 10),
    ZOMBIES(Job.HUNTER, 20, () -> EntityType.ZOMBIE), SKELETONS(Job.HUNTER, 15, () -> EntityType.SKELETON), CREEPERS(Job.HUNTER, 10, () -> EntityType.CREEPER),
    SPIDERS(Job.HUNTER, 12, () -> EntityType.SPIDER), ENDERMEN(Job.HUNTER, 6, () -> EntityType.ENDERMAN), BLAZES(Job.HUNTER, 10, () -> EntityType.BLAZE),
    DROWNED(Job.HUNTER, 10, () -> EntityType.DROWNED), WITHER_SKELETONS(Job.HUNTER, 8, () -> EntityType.WITHER_SKELETON),
    POTIONS(Job.ALCHEMIST, 9);

    public static final int JOB_EXPERIENCE = 800;
    public final Job job;
    public final int goal;
    private final String ore;
    private final Supplier<EntityType<?>> creature;

    Contract(Job job, int goal) {
        this(job, goal, null, null);
    }

    Contract(Job job, int goal, String ore) {
        this(job, goal, ore, null);
    }

    Contract(Job job, int goal, Supplier<EntityType<?>> creature) {
        this(job, goal, null, creature);
    }

    Contract(Job job, int goal, String ore, Supplier<EntityType<?>> creature) {
        this.job = job;
        this.goal = goal;
        this.ore = ore;
        this.creature = creature;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** False when the ore is not in this world. */
    public boolean possible() {
        return switch (this) {
            case PALADIUM -> Profiles.server().get(Rate.PALADIUM_ORE) > 0;
            case TITANE -> Profiles.server().get(Rate.TITANE_ORE) > 0;
            case AMETHYST -> Profiles.server().get(Rate.AMETHYST_ORE) > 0;
            default -> true;
        };
    }

    public boolean counts(Object what) {
        if (ore != null) return what instanceof BlockState state && state.is(BlockTags.create(new ResourceLocation("forge", "ores/" + ore)));
        if (creature != null) return what == creature.get();
        return what == this;
    }

    public static Contract byId(String id) {
        for (Contract contract : values()) if (contract.id().equals(id)) return contract;
        return ZOMBIES;
    }
}
