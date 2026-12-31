package net.mew.repalamod.worldgen;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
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
import net.mew.repalamod.content.cave.CavernFeature;
import net.mew.repalamod.content.dungeon.ForgottenVaultFeature;
import net.mew.repalamod.content.dungeon.DungeonFeature;
import net.mew.repalamod.content.dungeon.TideTowerFeature;
import net.mew.repalamod.content.outpost.OutpostFeature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import com.mojang.serialization.Codec;

@Mod.EventBusSubscriber
public class StructureFeature extends Feature<StructureFeatureConfiguration> {
	public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, RepalamodMod.MODID);
	public static final RegistryObject<Feature<?>> STRUCTURE_FEATURE = FEATURES.register("structure_feature", () -> new StructureFeature(StructureFeatureConfiguration.CODEC, false));
	/** The gold of the structure becomes one to three {@link Treasure treasures}. */
	public static final RegistryObject<Feature<?>> TREASURE_STRUCTURE_FEATURE = FEATURES.register("treasure_structure_feature", () -> new StructureFeature(StructureFeatureConfiguration.CODEC, true));

	public static final RegistryObject<Feature<?>> FORGOTTEN_VAULT = FEATURES.register("forgotten_vault", () -> new ForgottenVaultFeature(NoneFeatureConfiguration.CODEC));

	public static final RegistryObject<Feature<?>> TIDE_TOWER = FEATURES.register("tide_tower", () -> new TideTowerFeature(NoneFeatureConfiguration.CODEC));

	public static final RegistryObject<Feature<?>> SANCTUARY = FEATURES.register("sanctuary", () -> new DungeonFeature(NoneFeatureConfiguration.CODEC));

	public static final RegistryObject<Feature<?>> OUTPOST = FEATURES.register("outpost", () -> new OutpostFeature(NoneFeatureConfiguration.CODEC));


	public static final RegistryObject<Feature<?>> CAVERN = FEATURES.register("cavern", () -> new CavernFeature(NoneFeatureConfiguration.CODEC));

	private final boolean treasure;

	public StructureFeature(Codec<StructureFeatureConfiguration> codec, boolean treasure) {
		super(codec);
		this.treasure = treasure;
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
				.addProcessor(new BlockIgnoreProcessor(config.ignoredBlocks().stream().map(Holder::get).toList()))
				.addProcessor(new TreeProcessor(treasure ? Treasure.count(random) : 0, random));
		BlockPos placePos = context.origin();
		placePos = placePos.subtract(trunk(template, placeSettings));
		template.placeInWorld(worldGenLevel, placePos, placePos, placeSettings, random, 2);
		return true;
	}

	/** The foot of the trunk, from the corner of the structure: it goes where the sapling was. */
	private static BlockPos trunk(StructureTemplate template, StructurePlaceSettings settings) {
		List<BlockPos> logs = Stream.of(ModBlocks.OSTRYA.log(), ModBlocks.OSTRYA.shinyLog()).flatMap(log -> template.filterBlocks(BlockPos.ZERO, settings, log.get()).stream()).map(StructureTemplate.StructureBlockInfo::pos).toList();
		int floor = logs.stream().mapToInt(BlockPos::getY).min().orElse(0);
		List<BlockPos> feet = logs.stream().filter(log -> log.getY() == floor).toList();
		double x = feet.stream().mapToInt(BlockPos::getX).average().orElse(0), z = feet.stream().mapToInt(BlockPos::getZ).average().orElse(0);
		return feet.stream().min(Comparator.comparingDouble(foot -> foot.distToLowCornerSqr(x, floor, z))).orElse(BlockPos.ZERO);
	}

	/** The leaves were saved as if a player had placed them, and the mods that fell trees leave those alone. */
	private static final class TreeProcessor extends StructureProcessor {
		private final RandomSource random;
		private int treasures;

		private TreeProcessor(int treasures, RandomSource random) {
			this.treasures = treasures;
			this.random = random;
		}

		@Override
		public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos from, BlockPos to, StructureTemplate.StructureBlockInfo raw, StructureTemplate.StructureBlockInfo placed, StructurePlaceSettings settings) {
			BlockState state = placed.state();
			if (state.is(Blocks.GOLD_BLOCK)) state = treasures-- > 0 ? Treasure.block(random) : ModBlocks.OSTRYA.shinyLog().get().defaultBlockState();
			else if (state.hasProperty(LeavesBlock.PERSISTENT) && Profiles.server().is(Toggle.MINI_MOD_COMPAT)) state = state.setValue(LeavesBlock.PERSISTENT, state.getValue(LeavesBlock.DISTANCE) >= LeavesBlock.DECAY_DISTANCE);
			else return placed;
			return new StructureTemplate.StructureBlockInfo(placed.pos(), state, placed.nbt());
		}

		@Override
		protected StructureProcessorType<?> getType() {
			return StructureProcessorType.NOP;
		}
	}
}
