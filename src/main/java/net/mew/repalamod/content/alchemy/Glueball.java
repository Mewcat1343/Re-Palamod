package net.mew.repalamod.content.alchemy;

import net.mew.repalamod.registry.ModItems;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;

import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/** The balls of glue moulded from one sap or two. Thrown, they leave a puddle for the first who walks in it. */
public enum Glueball implements StringRepresentable {
    GREEN("green", 0x3C7A2B, Sap.OSTRYA, null, target -> give(target, MobEffects.MOVEMENT_SLOWDOWN, 2, 1)),
    BLUE("blue", 0x3F7AD8, Sap.JACARANDA, null, target -> {
        target.push(0, 1.1D, 0);
        target.hurtMarked = true;
        target.fallDistance = 0;
    }),
    YELLOW("yellow", 0xE8DC1E, Sap.JUDEECERCIS, null, target -> {
        give(target, MobEffects.CONFUSION, 10, 0);
        give(target, MobEffects.BLINDNESS, 3, 0);
    }),
    RED("red", 0xC8283A, Sap.MAPLE, null, target -> {
        if (target instanceof LivingEntity living) living.heal(2);
    }),
    ORANGE("orange", 0xFF5A0A, Sap.MAPLE, Sap.JUDEECERCIS, target -> {
        target.setSecondsOnFire(5);
        give(target, MobEffects.MOVEMENT_SPEED, 3, 1);
    }),
    GRAY("gray", 0xA8A8A8, Sap.MAPLE, Sap.OSTRYA, target -> give(target, MobEffects.NIGHT_VISION, 300, 0)),
    PURPLE("purple", 0x7A4AE8, Sap.MAPLE, Sap.JACARANDA, target -> give(target, MobEffects.REGENERATION, 6, 0)),
    GREEN_FLASH("green_flash", 0x3CF03C, Sap.JUDEECERCIS, Sap.OSTRYA, target -> give(target, MobEffects.POISON, 2, 1)),
    GREEN_DARK("green_dark", 0x8CAA46, Sap.JUDEECERCIS, Sap.JACARANDA, target -> give(target, MobEffects.DIG_SPEED, 3, 0)),
    CYAN("cyan", 0x3CF0C8, Sap.OSTRYA, Sap.JACARANDA, target -> {
        if (target instanceof LivingEntity living) living.removeAllEffects();
    });

    private final String name;
    public final int color;
    public final Sap first;
    @Nullable
    public final Sap second;
    final Consumer<Entity> effect;

    Glueball(String name, int color, Sap first, @Nullable Sap second, Consumer<Entity> effect) {
        this.name = name;
        this.color = color;
        this.first = first;
        this.second = second;
        this.effect = effect;
    }

    private static void give(Entity target, MobEffect effect, int seconds, int amplifier) {
        if (target instanceof LivingEntity living) living.addEffect(new MobEffectInstance(effect, seconds * 20, amplifier));
    }

    /** What these saps make, in any order; the second is null when there is only one. */
    @Nullable
    public static Glueball of(Sap one, @Nullable Sap other) {
        for (Glueball ball : values()) if (ball.first == one && ball.second == other || ball.second == one && ball.first == other) return ball;
        return null;
    }

    public Item item() {
        return ModItems.GLUEBALLS.get(this).get();
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
