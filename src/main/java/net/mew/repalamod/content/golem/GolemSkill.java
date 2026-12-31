package net.mew.repalamod.content.golem;

import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.util.Locale;

/** The skill tree of the golem: price in points, place in the window, and the skill to know before. */
public enum GolemSkill {
    GOLEMANCY(1, 300, 300, null, "golemancie"),
    UTILS(0, 300, 230, GOLEMANCY, "utils"), WAR(0, 250, 350, GOLEMANCY, "war"), FARMER(0, 350, 350, GOLEMANCY, "farmer"),
    INNOVATIVE(1, 300, 180, UTILS, "innovative"), GREEDY(1, 300, 140, INNOVATIVE, "greedy"),
    /** Does nothing, as on Paladium, where it is switched off. */
    MECAGOLEM(1, 300, 100, GREEDY, "mecagolem"),
    DISCREET(1, 325, 40, MECAGOLEM, "discreet"), INBOX(1, 275, 40, MECAGOLEM, "inbox"),
    STORAGE(2, 200, 100, GREEDY, "stockage"), HOUSEWORK(1, 200, 40, STORAGE, "housework"),
    WITHER_HUNTER(2, 400, 100, GREEDY, "witherhunter"), ALERT(5, 400, 40, WITHER_HUNTER, "alert"),
    FIGHTER(5, 200, 400, WAR, "fighter"), BERSERKER(2, 200, 460, FIGHTER, "berserker"), FIGHTER_2(3, 200, 520, BERSERKER, "fighter2"),
    ADVANCED_RESISTANCE(2, 200, 580, FIGHTER_2, "advanced_resistance"), SPECIALIZED_RESISTANCE(2, 200, 640, ADVANCED_RESISTANCE, "specialized_resistance"),
    CARNAGE(3, 150, 460, BERSERKER, "carnage"), ACCELERATION(2, 150, 520, CARNAGE, "acceleration"), LAST_BREATH(3, 150, 580, ACCELERATION, "last_breath"),
    MAD_GOLEM(10, 150, 640, LAST_BREATH, "mad_golem"),
    MAGICIAN(2, 250, 460, BERSERKER, "magician"), DESYNCHRONIZATION(3, 250, 520, MAGICIAN, "desynchronization"), DISMEMBERMENT(4, 250, 580, DESYNCHRONIZATION, "dismemberment"),
    PACIFICATION(1, 400, 400, FARMER, "pacification"), INDUSTRIAL_REGIME(1, 400, 460, PACIFICATION, "industrial_regime"),
    IRON_MAKER(2, 400, 520, INDUSTRIAL_REGIME, "iron_maker"), AMETHYST_MAKER(2, 400, 580, IRON_MAKER, "amethyst_maker"),
    TITANE_MAKER(2, 400, 640, AMETHYST_MAKER, "titane_maker"), PALADIUM_MAKER(3, 400, 700, TITANE_MAKER, "paladium_maker"),
    MULTIPLICATION(1, 450, 460, INDUSTRIAL_REGIME, "multiplication"), MULTIPLICATION_2(2, 450, 520, MULTIPLICATION, "multiplication2"),
    MULTIPLICATION_3(3, 450, 580, MULTIPLICATION_2, "multiplication3"),
    SHIELD(2, 350, 460, INDUSTRIAL_REGIME, "shield");

    public static final GolemSkill[] VALUES = values();
    public final int price, x, y;
    @Nullable
    public final GolemSkill before;
    public final String icon;

    GolemSkill(int price, int x, int y, @Nullable GolemSkill before, String icon) {
        this.price = price;
        this.x = x;
        this.y = y;
        this.before = before;
        this.icon = icon;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component title() {
        return Component.translatable("golem.repalamod.skill." + id());
    }

    public Component text() {
        return Component.translatable("golem.repalamod.skill." + id() + ".info");
    }
}
