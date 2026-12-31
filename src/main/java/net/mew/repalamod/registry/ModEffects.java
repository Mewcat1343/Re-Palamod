package net.mew.repalamod.registry;

import net.mew.repalamod.RepalamodMod;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The effects of Paladium that the game has not. What they do is in {@code content/effect} and {@code client/effect}. */
public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, RepalamodMod.MODID);

    /** The world is seen upside down. */
    public static final RegistryObject<MobEffect> UPSIDE_DOWN = effect("upside_down", MobEffectCategory.HARMFUL, 0x9A4DFF);
    /** Forward is backward, left is right. */
    public static final RegistryObject<MobEffect> INVERSION = effect("inversion", MobEffectCategory.HARMFUL, 0xFF5AA0);
    /** Hops without end. */
    public static final RegistryObject<MobEffect> BUNNY = effect("bunny", MobEffectCategory.HARMFUL, 0xF3E3C2);
    /** Neither walks nor jumps. */
    public static final RegistryObject<MobEffect> PARALYSIS = EFFECTS.register("paralysis", () -> new Plain(MobEffectCategory.HARMFUL, 0xFFD23A)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, "5f0d6d3c-9f0e-4a52-8b8b-0b2f6f2a9d11", -1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL)
            .addAttributeModifier(Attributes.FLYING_SPEED, "7c1d1c0e-2f5d-4c0f-9f0e-6e5a4a0c1b22", -1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL));
    /** Sulfuric water does nothing. */
    public static final RegistryObject<MobEffect> SULFURIC_PROTECTION = effect("sulfuric_protection", MobEffectCategory.BENEFICIAL, 0xC6E03A);
    /** Hides the armour and what is held too: the game leaves both in sight. */
    public static final RegistryObject<MobEffect> TRUE_INVISIBILITY = effect("true_invisibility", MobEffectCategory.BENEFICIAL, 0xBFD8E8);

    private ModEffects() {}

    private static RegistryObject<MobEffect> effect(String id, MobEffectCategory category, int color) {
        return EFFECTS.register(id, () -> new Plain(category, color));
    }

    private static final class Plain extends MobEffect {
        private Plain(MobEffectCategory category, int color) {
            super(category, color);
        }
    }
}
