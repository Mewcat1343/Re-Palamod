package net.mew.repalamod.content.golem;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Everything a golem is, whether it walks, sleeps in a stone or works in a box. */
public final class GolemSheet {
    /** A golem that ate {@code WEAR} kibbles for one metal stops until it is repaired. */
    public static final int MAX_LEVEL = 40, WEAR = 1920, DURABILITY = 144;
    public static final int WHITELIST = 0, NAME = 1, SKIN = 2, PARTICLES = 3, HAT = 4, GEAR = 5;

    @Nullable
    public UUID owner;
    public String ownerName = "";
    public int level, points, durability = DURABILITY;
    /** Experience since the last level. */
    public int part;
    public final int[] wear = new int[GolemMetal.VALUES.length];
    public final NonNullList<ItemStack> gear = NonNullList.withSize(GEAR, ItemStack.EMPTY);
    private final Set<GolemSkill> skills = EnumSet.noneOf(GolemSkill.class);
    private final Map<GolemChoice, Integer> choices = new EnumMap<>(GolemChoice.class);

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putString("OwnerName", ownerName);
        tag.putInt("Level", level);
        tag.putInt("Xp", part);
        tag.putInt("Points", points);
        tag.putInt("Durability", durability);
        tag.putIntArray("Wear", wear.clone());
        ListTag known = new ListTag();
        for (GolemSkill skill : skills) known.add(StringTag.valueOf(skill.id()));
        tag.put("Skills", known);
        CompoundTag chosen = new CompoundTag();
        choices.forEach((choice, answer) -> chosen.putInt(choice.name(), answer));
        tag.put("Choices", chosen);
        return ContainerHelper.saveAllItems(tag, gear);
    }

    public static GolemSheet load(CompoundTag tag) {
        GolemSheet sheet = new GolemSheet();
        if (tag.hasUUID("Owner")) sheet.owner = tag.getUUID("Owner");
        sheet.ownerName = tag.getString("OwnerName");
        sheet.level = Math.max(0, Math.min(MAX_LEVEL, tag.getInt("Level")));
        sheet.part = Math.max(0, tag.getInt("Xp"));
        sheet.points = Math.max(0, tag.getInt("Points"));
        if (tag.contains("Durability")) sheet.durability = Math.max(0, Math.min(DURABILITY, tag.getInt("Durability")));
        int[] worn = tag.getIntArray("Wear");
        System.arraycopy(worn, 0, sheet.wear, 0, Math.min(worn.length, sheet.wear.length));
        ListTag known = tag.getList("Skills", Tag.TAG_STRING);
        for (GolemSkill skill : GolemSkill.VALUES) if (known.contains(StringTag.valueOf(skill.id()))) sheet.skills.add(skill);
        CompoundTag chosen = tag.getCompound("Choices");
        for (GolemChoice choice : GolemChoice.VALUES) if (chosen.contains(choice.name())) sheet.choose(choice, chosen.getInt(choice.name()));
        ContainerHelper.loadAllItems(tag, sheet.gear);
        return sheet;
    }

    // --- Level ------------------------------------------------------------------------------------------------------

    /** Experience from the level before to this one: 1000, then five percent more each time. */
    public static int step(int level) {
        int xp = 1000;
        for (int i = 1; i < level; i++) xp += (int) (xp * 0.05F);
        return xp;
    }

    /** One point of skill by level. */
    public void gain(int xp) {
        part += xp * (has(GolemSkill.GREEDY) ? 2 : 1);
        while (level < MAX_LEVEL && part >= step(level + 1)) {
            part -= step(++level);
            points++;
        }
        if (level == MAX_LEVEL) part = 0;
    }

    // --- Skills -----------------------------------------------------------------------------------------------------

    public boolean has(GolemSkill skill) {
        return skills.contains(skill);
    }

    public boolean canLearn(GolemSkill skill) {
        return !has(skill) && points >= skill.price && (skill.before == null || has(skill.before))
                && !(skill == GolemSkill.WAR && has(GolemSkill.FARMER)) && !(skill == GolemSkill.FARMER && has(GolemSkill.WAR));
    }

    public boolean learn(GolemSkill skill) {
        if (!canLearn(skill)) return false;
        points -= skill.price;
        return skills.add(skill);
    }

    public int choice(GolemChoice choice) {
        return choices.getOrDefault(choice, choice.usual);
    }

    public void choose(GolemChoice choice, int answer) {
        if (answer >= 1 && answer <= choice.answers) choices.put(choice, answer);
    }

    /** The skill, and this answer to its question. */
    public boolean chose(GolemChoice choice, int answer) {
        return has(choice.skill) && choice(choice) == answer;
    }

    /** The best metal it can make. */
    @Nullable
    public GolemMetal best() {
        GolemMetal best = null;
        for (GolemMetal metal : GolemMetal.VALUES) if (has(metal.skill)) best = metal;
        return best;
    }

    /** The one its owner chose, or the best it knows. */
    @Nullable
    public GolemMetal metal() {
        GolemMetal best = best();
        return best == null ? null : GolemMetal.VALUES[Math.min(best.ordinal(), choice(GolemChoice.METAL) - 1)];
    }

    // --- Strength ---------------------------------------------------------------------------------------------------

    public float health() {
        return (has(GolemSkill.BERSERKER) ? 220 : 200) + 125 * level;
    }

    public float damage() {
        if (has(GolemSkill.PACIFICATION)) return 0;
        return (has(GolemSkill.FIGHTER_2) ? 7.8F : has(GolemSkill.FIGHTER) ? 6.6F : 6.0F) + 0.25F * level;
    }

    public double speed() {
        return has(GolemSkill.PACIFICATION) ? 0 : has(GolemSkill.ACCELERATION) ? 0.2875D : 0.25D;
    }

    /** How many golems like this one a chunk may hold. */
    public int crowd() {
        return has(GolemSkill.MULTIPLICATION_3) ? 256 : has(GolemSkill.MULTIPLICATION_2) ? 128 : has(GolemSkill.MULTIPLICATION) ? 64 : has(GolemSkill.PACIFICATION) ? 2 : 1;
    }

    /** The metal whose work wore it out, which stops it. */
    @Nullable
    public GolemMetal broken() {
        for (GolemMetal metal : GolemMetal.VALUES) if (wear[metal.ordinal()] >= WEAR) return metal;
        return null;
    }

    // --- Friends ----------------------------------------------------------------------------------------------------

    public boolean isOwner(Player player) {
        return player.getUUID().equals(owner);
    }

    /** The owner and the names of the list it carries. */
    public boolean knows(Player player) {
        return isOwner(player) || GolemItems.names(gear.get(WHITELIST)).stream().anyMatch(player.getGameProfile().getName()::equalsIgnoreCase);
    }

    public String name() {
        return GolemItems.name(gear.get(NAME));
    }
}
