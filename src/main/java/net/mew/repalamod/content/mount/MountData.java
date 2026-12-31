package net.mew.repalamod.content.mount;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

import java.util.UUID;

/** All that a mount is once it lives in a gem, in a stable or with its owner. */
public final class MountData {
    public static final int MAX_LEVEL = 100, MAX_FOOD = 10_000, KIBBLE = 250, SUMMON_LEVEL = 10;
    /** Ticks of a bandage, and the part of the health it gives back. Paladium takes an hour and a half. */
    public static final int CARE_TICKS = 2400;
    public static final float CARE = 0.1F, HEALED = 0.3F;
    /** Points of the wiki are divided by this: a world alone gives much less experience than a server. */
    private static final int XP_RATE = 10;
    private static final int[] STEPS = new int[MAX_LEVEL + 1];

    static {
        for (int level = 2; level <= MAX_LEVEL; level++) STEPS[level] = STEPS[level - 1] + (int) Math.ceil(Math.pow(level, 2.5) / XP_RATE);
    }

    public final UUID id;
    public final MountKind kind;
    public String name = "";
    public int xp, food = MAX_FOOD, shared = 50, care;
    public float health;
    /** Killed: it cannot be called before it is healed. */
    public boolean wounded;
    public boolean tame;

    public MountData(UUID id, MountKind kind) {
        this.id = id;
        this.kind = kind;
        health = maxHealth();
    }

    public static MountData wild(MountKind kind) {
        return new MountData(UUID.randomUUID(), kind);
    }

    public static MountData any(RandomSource random) {
        return wild(MountKind.values()[random.nextInt(MountKind.values().length)]);
    }

    /** Experience a level begins at. */
    public static int step(int level) {
        return STEPS[Mth.clamp(level, 1, MAX_LEVEL)];
    }

    public static int level(int xp) {
        int level = 1;
        while (level < MAX_LEVEL && xp >= STEPS[level + 1]) level++;
        return level;
    }

    public int level() {
        return level(xp);
    }

    /** 1 at the last level. */
    public float progress() {
        int level = level();
        return level == MAX_LEVEL ? 1.0F : (xp - step(level)) / (float) (step(level + 1) - step(level));
    }

    public float maxHealth() {
        return kind.healthPerLevel * level();
    }

    public int slots() {
        return kind.slots * level() / MAX_LEVEL;
    }

    /** True when a level was reached. */
    public boolean gain(int amount) {
        int before = level();
        float most = maxHealth();
        xp = Math.min(step(MAX_LEVEL), xp + amount);
        health += maxHealth() - most;
        return level() > before;
    }

    public void heal(float amount) {
        health = Mth.clamp(health + amount, 0, maxHealth());
        if (health >= maxHealth() * HEALED - 0.01F) wounded = false;
    }

    public Component title() {
        return name.isEmpty() ? kind.title() : Component.literal(name);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", id);
        tag.putString("Kind", kind.id());
        tag.putString("Name", name);
        tag.putInt("Xp", xp);
        tag.putInt("Food", food);
        tag.putInt("Shared", shared);
        tag.putInt("Care", care);
        tag.putFloat("Health", health);
        tag.putBoolean("Wounded", wounded);
        tag.putBoolean("Tame", tame);
        return tag;
    }

    public static MountData load(CompoundTag tag) {
        MountData data = new MountData(tag.hasUUID("Id") ? tag.getUUID("Id") : UUID.randomUUID(), MountKind.byName(tag.getString("Kind")));
        data.name = tag.getString("Name");
        data.xp = Mth.clamp(tag.getInt("Xp"), 0, step(MAX_LEVEL));
        data.food = Mth.clamp(tag.getInt("Food"), 0, MAX_FOOD);
        data.shared = Mth.clamp(tag.getInt("Shared"), 0, 100);
        data.care = Math.max(0, tag.getInt("Care"));
        data.wounded = tag.getBoolean("Wounded");
        data.health = Mth.clamp(tag.getFloat("Health"), 0, data.maxHealth());
        data.tame = tag.getBoolean("Tame");
        return data;
    }
}
