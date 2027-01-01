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

    public static final RegistryObject<SoundEvent> ELEPHANT_AMBIENT = sound("elephant_ambient");
    public static final RegistryObject<SoundEvent> ELEPHANT_TRUMPET = sound("elephant_trumpet");

    // those of the dungeons of Paladium
    public static final RegistryObject<SoundEvent> DUNGEON_ERROR = sound("dungeon_error");
    public static final RegistryObject<SoundEvent> DUNGEON_SUCCESS = sound("dungeon_success");
    public static final RegistryObject<SoundEvent> DUNGEON_RESPAWN = sound("dungeon_respawn");
    public static final RegistryObject<SoundEvent> JAR_BREAK = sound("jar_break");
    public static final RegistryObject<SoundEvent> LOOT_SPAWN = sound("loot_spawn");
    public static final RegistryObject<SoundEvent> LOOT_FLIP = sound("loot_flip");
    public static final RegistryObject<SoundEvent> LOOT_COMMON = sound("loot_common");
    public static final RegistryObject<SoundEvent> LOOT_RARE = sound("loot_rare");
    public static final RegistryObject<SoundEvent> LOOT_EPIC = sound("loot_epic");
    public static final RegistryObject<SoundEvent> LOOT_LEGENDARY = sound("loot_legendary");
    public static final RegistryObject<SoundEvent> DUNGEON_ROOM_MUSIC = sound("dungeon_room_music");
    public static final RegistryObject<SoundEvent> DUNGEON_HUB_MUSIC = sound("dungeon_hub_music");

    // those of the mounts of Paladium
    public static final RegistryObject<SoundEvent> MOUNT_SUMMON = sound("mount_summon");
    public static final RegistryObject<SoundEvent> MOUNT_UNSUMMON = sound("mount_unsummon");
    public static final RegistryObject<SoundEvent> RAVIROK_IDLE = sound("ravirok_idle");
    public static final RegistryObject<SoundEvent> RAVIROK_FLAP = sound("ravirok_flap");
    public static final RegistryObject<SoundEvent> TEDAROK_IDLE = sound("tedarok_idle");
    public static final RegistryObject<SoundEvent> TEDAROK_WALK = sound("tedarok_walk");
    public static final RegistryObject<SoundEvent> DANCAROK_IDLE = sound("dancarok_idle");
    public static final RegistryObject<SoundEvent> DANCAROK_WALK = sound("dancarok_walk");
    public static final RegistryObject<SoundEvent> DANCAROK_JUMP = sound("dancarok_jump");
    public static final RegistryObject<SoundEvent> DANCAROK_DESTROY = sound("dancarok_destroy");

    // those of the caves of Paladium
    public static final RegistryObject<SoundEvent> GEODE_CRACKER = sound("geode_cracker");
    public static final RegistryObject<SoundEvent> GEODE_CRUSHER = sound("geode_crusher");
    public static final RegistryObject<SoundEvent> GEODE_COMMON = sound("geode_common");
    public static final RegistryObject<SoundEvent> GEODE_RARE = sound("geode_rare");
    public static final RegistryObject<SoundEvent> GEODE_EPIC = sound("geode_epic");
    public static final RegistryObject<SoundEvent> GEODE_LEGENDARY = sound("geode_legendary");
    public static final RegistryObject<SoundEvent> CAVE_STONE = sound("cave_stone");
    public static final RegistryObject<SoundEvent> CAVE_TOXIC = sound("cave_toxic");
    public static final RegistryObject<SoundEvent> CAVE_VOLCANIC = sound("cave_volcanic");

    private ModSounds() {}

    private static RegistryObject<SoundEvent> sound(String id) {
        return SOUNDS.register(id, () -> SoundEvent.createVariableRangeEvent(RepalamodMod.id(id)));
    }
}
