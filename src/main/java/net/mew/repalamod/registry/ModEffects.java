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

    /** Those below come from the lucky blocks. What is hit flies away. */
    public static final RegistryObject<MobEffect> LAUNCHING_HANDS = effect("launching_hands", MobEffectCategory.HARMFUL, 0xFF7A1A);
    /** Seen as a cow. */
    public static final RegistryObject<MobEffect> COW = effect("cow", MobEffectCategory.NEUTRAL, 0x4A3728);
    /** Flies as in creative. */
    public static final RegistryObject<MobEffect> SUPERMAN = effect("superman", MobEffectCategory.BENEFICIAL, 0x2B5BFF);
    public static final RegistryObject<MobEffect> FIRE_MAN = effect("fire_man", MobEffectCategory.BENEFICIAL, 0xFF5A00);
    public static final RegistryObject<MobEffect> MUSICAL_STEPS = effect("musical_steps", MobEffectCategory.BENEFICIAL, 0x5AD65A);
    /** Creatures and items come closer. */
    public static final RegistryObject<MobEffect> MAGNETIC = effect("magnetic", MobEffectCategory.HARMFUL, 0xC03030);
    /** Goes back a little now and then, as with a bad connection. */
    public static final RegistryObject<MobEffect> LAG = effect("lag", MobEffectCategory.HARMFUL, 0x808080);
    public static final RegistryObject<MobEffect> EXPLOSIVE_SNEAK = effect("explosive_sneak", MobEffectCategory.HARMFUL, 0xD03018);
    public static final RegistryObject<MobEffect> FART = effect("fart", MobEffectCategory.HARMFUL, 0x7A9A3A);
    public static final RegistryObject<MobEffect> NO_JUMP = effect("no_jump", MobEffectCategory.HARMFUL, 0x604040);
    public static final RegistryObject<MobEffect> NO_FORWARD = effect("no_forward", MobEffectCategory.HARMFUL, 0x406040);
    public static final RegistryObject<MobEffect> THIRD_PERSON = effect("third_person", MobEffectCategory.HARMFUL, 0x404080);
    public static final RegistryObject<MobEffect> BLURRY = effect("blurry", MobEffectCategory.HARMFUL, 0xA0A0C0);
    public static final RegistryObject<MobEffect> SILENT_FILM = effect("silent_film", MobEffectCategory.HARMFUL, 0xC8C8C8);
    public static final RegistryObject<MobEffect> ROSE_VIEW = effect("rose_view", MobEffectCategory.HARMFUL, 0xFF8AC8);
    public static final RegistryObject<MobEffect> EYE_PATCH = effect("eye_patch", MobEffectCategory.HARMFUL, 0x101010);
    public static final RegistryObject<MobEffect> MISSING_TEXTURES = effect("missing_textures", MobEffectCategory.HARMFUL, 0xF800F8);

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
