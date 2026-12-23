/*
 *    MCreator note: This file will be REGENERATED on each build.
 */
package net.mew.repalamod.init;

import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.DeferredRegister;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.ResourceLocation;

import net.mew.repalamod.RepalamodMod;

public class RepalamodModSounds {
	public static final DeferredRegister<SoundEvent> REGISTRY = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, RepalamodMod.MODID);
	public static final RegistryObject<SoundEvent> AMETHYST_BOX_OPEN = REGISTRY.register("amethyst_box_open", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("repalamod", "amethyst_box_open")));
	public static final RegistryObject<SoundEvent> ANTI_FUZE = REGISTRY.register("anti_fuze", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("repalamod", "anti_fuze")));
	public static final RegistryObject<SoundEvent> FUZE_REINE_DES_NEIGES = REGISTRY.register("fuze_reine_des_neiges", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("repalamod", "fuze_reine_des_neiges")));
	public static final RegistryObject<SoundEvent> ON_M_APPELLE_FUZEIII = REGISTRY.register("on-m-appelle-fuzeiii", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("repalamod", "on-m-appelle-fuzeiii")));
	public static final RegistryObject<SoundEvent> GANGNAM_STYLE = REGISTRY.register("gangnam_style", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("repalamod", "gangnam_style")));
	public static final RegistryObject<SoundEvent> KUMIZ = REGISTRY.register("kumiz", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("repalamod", "kumiz")));
	public static final RegistryObject<SoundEvent> NG = REGISTRY.register("ng", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("repalamod", "ng")));
	public static final RegistryObject<SoundEvent> MIICHALLGEN = REGISTRY.register("miichallgen", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("repalamod", "miichallgen")));
	public static final RegistryObject<SoundEvent> ROULLETTEPALA = REGISTRY.register("roullettepala", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("repalamod", "roullettepala")));
	public static final RegistryObject<SoundEvent> NOEL = REGISTRY.register("noel", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("repalamod", "noel")));
	public static final RegistryObject<SoundEvent> PALADIUM_GO = REGISTRY.register("paladium_go", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("repalamod", "paladium_go")));
	public static final RegistryObject<SoundEvent> PALADIUM_BEST_SONG = REGISTRY.register("paladium_best_song", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("repalamod", "paladium_best_song")));
	public static final RegistryObject<SoundEvent> REFUZAY = REGISTRY.register("refuzay", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("repalamod", "refuzay")));
	public static final RegistryObject<SoundEvent> HALLOWEEN = REGISTRY.register("halloween", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("repalamod", "halloween")));
	public static final RegistryObject<SoundEvent> MODDED_SPAWNER_BREAKING_SOUND = REGISTRY.register("modded_spawner_breaking_sound", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("repalamod", "modded_spawner_breaking_sound")));
}