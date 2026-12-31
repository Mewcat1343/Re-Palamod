package net.mew.repalamod.worldgen;

import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.fml.common.Mod;

import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.dungeon.ForgottenVaultFeature;
import net.mew.repalamod.content.dungeon.SanctuaryFeature;
import net.mew.repalamod.content.dungeon.TideTowerFeature;
import net.mew.repalamod.content.corruption.CorruptedFeature;
import net.mew.repalamod.content.outpost.OutpostFeature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import com.mojang.serialization.Codec;

@Mod.EventBusSubscriber
public class StructureFeature extends Feature<StructureFeatureConfiguration> {
	public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, RepalamodMod.MODID);
	public static final RegistryObject<Feature<?>> STRUCTURE_FEATURE = FEATURES.register("structure_feature", () -> new StructureFeature(StructureFeatureConfiguration.CODEC));

	public static final RegistryObject<Feature<?>> FORGOTTEN_VAULT = FEATURES.register("forgotten_vault", () -> new ForgottenVaultFeature(NoneFeatureConfiguration.CODEC));

	public static final RegistryObject<Feature<?>> TIDE_TOWER = FEATURES.register("tide_tower", () -> new TideTowerFeature(NoneFeatureConfiguration.CODEC));

	public static final RegistryObject<Feature<?>> SANCTUARY = FEATURES.register("sanctuary", () -> new SanctuaryFeature(NoneFeatureConfiguration.CODEC));

	public static final RegistryObject<Feature<?>> OUTPOST = FEATURES.register("outpost", () -> new OutpostFeature(NoneFeatureConfiguration.CODEC));

	public static final RegistryObject<Feature<?>> CORRUPTED_RUIN = FEATURES.register("corrupted_ruin", () -> new CorruptedFeature(NoneFeatureConfiguration.CODEC, true));
	public static final RegistryObject<Feature<?>> CORRUPTED_GROWTH = FEATURES.register("corrupted_growth", () -> new CorruptedFeature(NoneFeatureConfiguration.CODEC, false));

	public StructureFeature(Codec<StructureFeatureConfiguration> codec) {
		super(codec);
	}

	public boolean place(FeaturePlaceContext<StructureFeatureConfiguration> context) {
		RandomSource random = context.random();
		WorldGenLevel worldGenLevel = context.level();
		StructureFeatureConfiguration config = context.config();
		Rotation rotation = config.randomRotation() ? Rotation.getRandom(random) : Rotation.NONE;
		Mirror mirror = config.randomMirror() ? Mirror.values()[random.nextInt(2)] : Mirror.NONE;
		// Load the structure template
		StructureTemplateManager structureManager = worldGenLevel.getLevel().getServer().getStructureManager();
		StructureTemplate template = structureManager.getOrCreate(config.structure());
		StructurePlaceSettings placeSettings = (new StructurePlaceSettings()).setRotation(rotation).setMirror(mirror).setRandom(random).setIgnoreEntities(false)
				.addProcessor(new BlockIgnoreProcessor(config.ignoredBlocks().stream().map(Holder::get).toList()));
		BlockPos placePos = context.origin().offset(StructureTemplate.calculateRelativePosition(placeSettings, new BlockPos(config.offset())));
		template.placeInWorld(worldGenLevel, placePos, placePos, placeSettings, random, 2);
		return true;
	}
}
