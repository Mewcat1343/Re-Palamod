package net.mew.repalamod.registry;

import net.mew.repalamod.RepalamodMod;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The files played by each sound are listed in assets/repalamod/sounds.json. */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, RepalamodMod.MODID);

    public static final RegistryObject<SoundEvent> AMETHYST_BOX_OPEN = sound("amethyst_box_open");
    public static final RegistryObject<SoundEvent> MODDED_SPAWNER_BREAKING_SOUND = sound("modded_spawner_breaking_sound");

    public static final RegistryObject<SoundEvent> ANTI_FUZE = sound("anti_fuze");
    public static final RegistryObject<SoundEvent> FUZE_REINE_DES_NEIGES = sound("fuze_reine_des_neiges");
    public static final RegistryObject<SoundEvent> ON_M_APPELLE_FUZEIII = sound("on-m-appelle-fuzeiii");
    public static final RegistryObject<SoundEvent> GANGNAM_STYLE = sound("gangnam_style");
    public static final RegistryObject<SoundEvent> KUMIZ = sound("kumiz");
    public static final RegistryObject<SoundEvent> NATIONS_GLORY = sound("ng");
    public static final RegistryObject<SoundEvent> MII_CHALLENGE = sound("miichallgen");
    public static final RegistryObject<SoundEvent> ROULETTE_PALADIUM = sound("roullettepala");
    public static final RegistryObject<SoundEvent> CHRISTMAS = sound("noel");
    public static final RegistryObject<SoundEvent> PALADIUM_GO = sound("paladium_go");
    public static final RegistryObject<SoundEvent> PALADIUM_BEST_SONG = sound("paladium_best_song");
    public static final RegistryObject<SoundEvent> REFUZAY = sound("refuzay");
    public static final RegistryObject<SoundEvent> HALLOWEEN = sound("halloween");

    public static final RegistryObject<SoundEvent> ANTIQUE_ARMOR_EQUIP = sound("antique_armor_equip");

    private ModSounds() {}

    private static RegistryObject<SoundEvent> sound(String id) {
        return SOUNDS.register(id, () -> SoundEvent.createVariableRangeEvent(RepalamodMod.id(id)));
    }
}
