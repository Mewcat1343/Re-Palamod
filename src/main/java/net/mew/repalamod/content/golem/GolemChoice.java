package net.mew.repalamod.content.golem;

import net.minecraft.network.chat.Component;

import java.util.Locale;

/** What some skills let the owner decide. Answers are counted from 1. */
public enum GolemChoice {
    WITHER(GolemSkill.WITHER_HUNTER, 2, 1), ADVANCED_RESISTANCE(GolemSkill.ADVANCED_RESISTANCE, 3, 2), SPECIALIZED_RESISTANCE(GolemSkill.SPECIALIZED_RESISTANCE, 4, 1),
    LAST_BREATH(GolemSkill.LAST_BREATH, 4, 1), MAGICIAN(GolemSkill.MAGICIAN, 4, 1), METAL(GolemSkill.IRON_MAKER, 4, 4);

    public static final GolemChoice[] VALUES = values();
    public final GolemSkill skill;
    public final int answers, usual;

    GolemChoice(GolemSkill skill, int answers, int usual) {
        this.skill = skill;
        this.answers = answers;
        this.usual = usual;
    }

    private String key() {
        return "golem.repalamod.choice." + name().toLowerCase(Locale.ROOT);
    }

    public Component title() {
        return Component.translatable(key());
    }

    public Component answer(int answer) {
        return Component.translatable(key() + "." + answer);
    }
}
