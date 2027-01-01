package net.mew.repalamod.content.cave;

import com.mojang.serialization.Codec;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.DecorBlocks;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/** Digs and dresses the part of a {@link Cavern} that falls in one chunk, and gives that part its biome. */
public class CavernFeature extends Feature<NoneFeatureConfiguration> {
    private static final int DRESSING = 3;
    /** Tries for a vein in each chunk, and the chance of a geode on each block of the ground. */
    private static final int VEINS = 6;
    private static final double GEODES = 0.0015D;
    /** What the walls and the ground are made of: the veins may take its place. */
    private static final Set<String> SKIN = Set.of("talikus_dirt", "red_dirt", "mossy_gray_cobble", "gray_cobble", "light_rock", "cracked_light_rock", "dark_rock", "cracked_dark_rock", "talikus_mossy_grass", "talikus_grass", "talikus_jungle_rock",
            "talikus_mossy_jungle_rock", "coral_sea_stone", "polished_coral_sea_stone", "mossy_sea_stone_bricks", "sea_stone", "polished_sea_stone", "dark_sand", "dark_orcish_rock", "cracked_dark_orcish_rock", "vitalys_soil", "vitalys_scarlet_marble");

    /** An ore of the walls: the rate of the world that rules it, how often it comes, the most blocks in a vein. */
    private record Ore(Supplier<Block> stone, Supplier<Block> deepslate, Rate rate, int weight, int most) {
        double share() {
            return weight * (rate == null ? 1 : Math.min(3, Profiles.server().get(rate)));
        }
    }

    public CavernFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        int minX = context.origin().getX() & ~15, minZ = context.origin().getZ() & ~15;
        if (!Profiles.server().is(Toggle.FALLENDOR) || level.getLevel().dimension() != Level.OVERWORLD || level.getMinBuildHeight() > -64) return false;
        Cavern cavern = Cavern.around(level.getSeed(), minX, minZ);
        return cavern != null && cavern.reaches(minX, minZ) && new Dig(level, cavern, minX, minZ, RandomSource.create(cavern.seed ^ minX * 341873128712L ^ minZ * 132897987541L)).run();
    }

    private record Dig(WorldGenLevel level, Cavern cavern, int minX, int minZ, RandomSource random, Cavern.Column[] columns) {
        private Dig(WorldGenLevel level, Cavern cavern, int minX, int minZ, RandomSource random) {
            this(level, cavern, minX, minZ, random, new Cavern.Column[256]);
        }

        private boolean run() {
            double edge = 1 + Cavern.SKIN / cavern.radius;
            boolean any = false;
            for (int i = 0; i < 256; i++) {
                Cavern.Column column = columns[i] = cavern.column(minX + (i & 15), minZ + (i >> 4));
                if (column.way() > edge) continue;
                any = true;
                carve(minX + (i & 15), minZ + (i >> 4), column);
            }
            for (Cavern.Room room : cavern.rooms()) any |= room(room);
            if (!any) return false;
            for (int i = 0; i < 256; i++) if (columns[i].open()) dress(minX + (i & 15), minZ + (i >> 4), columns[i]);
            veins();
            biome();
            return true;
        }

        private Stratum kind() {
            return cavern.stratum;
        }

        private void set(BlockPos pos, BlockState state) {
            level.setBlock(pos, state, 2);
        }

        private boolean mine(BlockPos pos) {
            return pos.getX() >> 4 == minX >> 4 && pos.getZ() >> 4 == minZ >> 4;
        }

        // --- The hollow ----------------------------------------------------------------------------------------------

        private void carve(int x, int z, Cavern.Column column) {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            boolean open = column.open();
            boolean falls = cavern.falls(x, z, column);
            int from = open ? column.floor() - DRESSING : kind().floor - 4, to = open ? column.ceiling() + DRESSING : kind().floor + 15;
            for (int y = from; y <= to; y++) {
                pos.set(x, y, z);
                if (open && y > column.floor() && y < column.ceiling()) {
                    set(pos, column.pool() && y <= cavern.liquid() ? liquid() : falls ? Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 8) : Blocks.CAVE_AIR.defaultBlockState());
                    continue;
                }
                // the water that falls comes from the roof
                if (falls && y == column.ceiling()) {
                    set(pos, Blocks.WATER.defaultBlockState());
                    continue;
                }
                BlockState old = level.getBlockState(pos);
                // the natural caves that meet this one stay open, except in the aquatic stratum
                boolean leak = !old.getFluidState().isEmpty() || old.isAir() && (kind() == Stratum.AQUATIC || open && y == column.floor());
                if (leak || old.is(BlockTags.OVERWORLD_CARVER_REPLACEABLES)) set(pos, open && y <= column.floor() ? ground(x, y, z, column) : wall(x, y, z));
            }
        }

        private BlockState liquid() {
            return (kind() == Stratum.AQUATIC ? Blocks.WATER : kind() == Stratum.TOXIC ? ModBlocks.SULFURIC_WATER.get() : Blocks.LAVA).defaultBlockState();
        }

        private BlockState pick(Block... blocks) {
            return blocks[random.nextInt(blocks.length)].defaultBlockState();
        }

        /** One of these decoration blocks of the mod. */
        private BlockState prop(String... ids) {
            return DecorBlocks.get(ids[random.nextInt(ids.length)]).defaultBlockState();
        }

        private BlockState wall(int x, int y, int z) {
            double noise = cavern.noise(x + y * 1.7D, z - y * 1.3D, 9);
            return switch (kind()) {
                case PLAINS -> noise > 0.45D ? prop("talikus_dirt", "red_dirt") : noise < -0.6D ? prop("mossy_gray_cobble", "gray_cobble") : prop("light_rock", "light_rock", "light_rock", "cracked_light_rock");
                case STONE -> noise > 0.4D ? prop("gray_cobble", "light_rock") : noise < -0.5D ? prop("dark_rock", "cracked_dark_rock") : prop("light_rock", "light_rock", "cracked_light_rock");
                case TOXIC -> noise > 0.2D ? prop("talikus_mossy_grass") : prop("talikus_jungle_rock", "talikus_jungle_rock", "talikus_mossy_jungle_rock");
                case AQUATIC -> noise > 0.55D ? prop("coral_sea_stone", "mossy_sea_stone_bricks") : prop("sea_stone", "sea_stone", "polished_sea_stone");
                case VOLCANIC -> noise > 0.4D ? prop("dark_orcish_rock", "cracked_dark_orcish_rock") : noise < -0.6D ? prop("vitalys_soil", "vitalys_scarlet_marble") : prop("dark_rock", "dark_rock", "cracked_dark_rock");
            };
        }

        private BlockState ground(int x, int y, int z, Cavern.Column column) {
            double noise = cavern.noise(x + 150, z + 150, 12);
            boolean top = y == column.floor();
            return switch (kind()) {
                case PLAINS -> prop(top ? "talikus_grass" : "talikus_dirt");
                case STONE -> noise > 0.4D ? prop("gray_cobble") : prop("light_rock", "light_rock", "cracked_light_rock");
                case TOXIC -> top && !column.pool() && noise > 0.5D ? Blocks.SLIME_BLOCK.defaultBlockState() : prop(top ? "talikus_mossy_grass" : "talikus_mossy_jungle_rock");
                case AQUATIC -> !top ? prop("sea_stone") : noise > 0.55D ? prop("coral_sea_stone", "polished_coral_sea_stone") : prop("dark_sand");
                // the magma keeps the heat that one sees
                case VOLCANIC -> noise > 0.45D ? random.nextInt(4) == 0 ? Blocks.MAGMA_BLOCK.defaultBlockState() : prop("vitalys_soil") : prop("dark_rock", "dark_rock", "cracked_dark_rock", "dark_orcish_rock");
            };
        }

        // --- What grows and lies there -------------------------------------------------------------------------------

        private boolean chance(double share) {
            return random.nextDouble() < share;
        }

        private void dress(int x, int z, Cavern.Column column) {
            BlockPos foot = new BlockPos(x, column.floor() + 1, z), roof = new BlockPos(x, column.ceiling() - 1, z);
            int room = column.ceiling() - column.floor() - 1;
            // trees and large mushrooms hold in their chunk: the next one may still be dug
            boolean inner = (x & 15) >= 3 && (x & 15) <= 12 && (z & 15) >= 3 && (z & 15) <= 12;
            boolean solid = level.getBlockState(foot.below()).isFaceSturdy(level, foot.below(), Direction.UP), hangs = level.getBlockState(roof.above()).isFaceSturdy(level, roof.above(), Direction.DOWN);
            if (!column.pool() && solid && chance(GEODES)) {
                set(foot, geode());
                return;
            }
            if (!column.pool() && solid && chance(0.0015D)) {
                set(foot, ModBlocks.XP_BUSH.get().defaultBlockState());
                return;
            }
            switch (kind()) {
                case PLAINS -> {
                    // a daylight that comes from nowhere
                    if (Math.floorMod(x, 7) == 3 && Math.floorMod(z, 7) == 3 && room > 5) set(foot.above(4), Blocks.LIGHT.defaultBlockState().setValue(BlockStateProperties.LEVEL, 15));
                    if (hangs && chance(0.022D)) set(roof.above(), Blocks.SHROOMLIGHT.defaultBlockState());
                    else if (hangs && chance(0.05D)) set(roof, Blocks.HANGING_ROOTS.defaultBlockState());
                    if (solid && chance(0.18D)) set(foot, pick(Blocks.GRASS, Blocks.GRASS, Blocks.GRASS, Blocks.FERN, Blocks.POPPY, Blocks.POPPY, Blocks.DANDELION, Blocks.OXEYE_DAISY));
                }
                case STONE -> {
                    if (hangs && chance(0.05D)) spikes(roof, Direction.DOWN, Math.min(3, room / 3));
                    if (!solid) return;
                    if (chance(0.035D)) spikes(foot, Direction.UP, Math.min(3, room / 3));
                    else if (chance(0.009D)) set(foot, Blocks.TORCH.defaultBlockState());
                    else if (chance(0.004D)) set(foot, pick(Blocks.COBWEB, Blocks.LANTERN));
                }
                case TOXIC -> {
                    if (hangs && chance(0.05D)) vines(roof, 1 + random.nextInt(Math.max(1, Math.min(6, room - 3))));
                    if (column.pool() || !solid) return;
                    if (inner && room > 8 && chance(0.01D)) mushroom(foot);
                    else if (chance(0.06D)) set(foot, pick(Blocks.BROWN_MUSHROOM, Blocks.MOSS_CARPET, Blocks.MOSS_CARPET, Blocks.GRASS));
                }
                case AQUATIC -> {
                    if (cavern.falls(x, z, column)) return;
                    if (hangs && chance(0.03D)) set(roof.above(), Blocks.SEA_LANTERN.defaultBlockState());
                    else if (hangs && chance(0.03D)) spikes(roof, Direction.DOWN, Math.min(3, room / 3));
                    else if (hangs && chance(0.03D)) vines(roof, 1 + random.nextInt(Math.max(1, Math.min(5, room - 9))));
                    if (column.pool()) sea(foot, cavern.liquid() - column.floor());
                    else if (solid && chance(0.09D)) set(foot, Blocks.MOSS_CARPET.defaultBlockState());
                }
                case VOLCANIC -> {
                    if (hangs && chance(0.012D)) set(roof.above(), Blocks.SHROOMLIGHT.defaultBlockState());
                    if (column.pool() || !solid) return;
                    if (chance(0.03D)) for (int i = random.nextInt(Math.min(5, room - 2)); i >= 0; i--) set(foot.above(i), Blocks.BASALT.defaultBlockState());
                    else if (level.getBlockState(foot.below()).is(Blocks.MAGMA_BLOCK) && chance(0.15D)) set(foot, Blocks.FIRE.defaultBlockState());
                    else if (chance(0.004D)) set(foot, pick(Blocks.CRYING_OBSIDIAN, ModBlocks.LAVA_OBSIDIAN.get()));
                }
            }
        }

        private BlockState geode() {
            int luck = random.nextInt(100) + 6 * kind().ordinal();
            return (luck > 112 ? ModBlocks.LEGENDARY_GEODE : luck > 94 ? ModBlocks.EPIC_GEODE : luck > 62 ? ModBlocks.RARE_GEODE : ModBlocks.COMMON_GEODE).get().defaultBlockState().setValue(GeodeBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random));
        }

        /** Purple, with a cap that glows, as on the pictures of Paladium. */
        private void mushroom(BlockPos foot) {
            int stem = 3 + random.nextInt(3);
            for (int i = 0; i < stem; i++) set(foot.above(i), Blocks.MUSHROOM_STEM.defaultBlockState());
            for (BlockPos at : BlockPos.betweenClosed(foot.offset(-2, stem - 1, -2), foot.offset(2, stem, 2))) {
                int side = Math.max(Math.abs(at.getX() - foot.getX()), Math.abs(at.getZ() - foot.getZ())), sum = Math.abs(at.getX() - foot.getX()) + Math.abs(at.getZ() - foot.getZ());
                boolean cap = at.getY() == foot.getY() + stem;
                if (cap ? side < 2 : side == 2 && sum < 4) set(at, random.nextInt(6) == 0 ? Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState() : Blocks.PURPLE_WOOL.defaultBlockState());
            }
        }

        private void vines(BlockPos roof, int length) {
            for (int i = 0; i < length; i++) {
                boolean end = i == length - 1;
                set(roof.below(i), (end ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT).defaultBlockState().setValue(CaveVines.BERRIES, end || random.nextInt(3) == 0));
            }
        }

        private void spikes(BlockPos from, Direction way, int most) {
            int length = 1 + random.nextInt(Math.max(1, most));
            for (int i = 0; i < length; i++) {
                DripstoneThickness size = i == length - 1 ? DripstoneThickness.TIP : i == length - 2 ? DripstoneThickness.FRUSTUM : DripstoneThickness.BASE;
                set(from.relative(way, i), Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(PointedDripstoneBlock.TIP_DIRECTION, way).setValue(PointedDripstoneBlock.THICKNESS, size));
            }
        }

        /** The bottom of a lake {@code room} blocks deep: nothing comes out of the water. */
        private void sea(BlockPos foot, int room) {
            double reef = cavern.noise(foot.getX() + 60, foot.getZ() + 60, 11);
            if (reef > 0.35D && chance(0.4D)) {
                int color = random.nextInt(5);
                Block block = List.of(Blocks.FIRE_CORAL_BLOCK, Blocks.BUBBLE_CORAL_BLOCK, Blocks.TUBE_CORAL_BLOCK, Blocks.HORN_CORAL_BLOCK, Blocks.BRAIN_CORAL_BLOCK).get(color);
                Block plant = List.of(Blocks.FIRE_CORAL, Blocks.BUBBLE_CORAL, Blocks.TUBE_CORAL, Blocks.HORN_CORAL, Blocks.BRAIN_CORAL).get(color);
                int tall = random.nextInt(Math.max(1, Math.min(4, room - 1)));
                for (int i = 0; i < tall; i++) set(foot.above(i), block.defaultBlockState());
                set(foot.above(tall), chance(0.3D) ? Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 1 + random.nextInt(4)) : plant.defaultBlockState());
            } else if (chance(0.03D)) set(foot.below(), Blocks.SEA_LANTERN.defaultBlockState());
            else if (chance(0.16D)) set(foot, Blocks.SEAGRASS.defaultBlockState());
            else if (chance(0.03D)) {
                int tall = Math.min(room, 2 + random.nextInt(Math.max(1, room - 1)));
                for (int i = 0; i < tall; i++) set(foot.above(i), i == tall - 1 ? Blocks.KELP.defaultBlockState().setValue(BlockStateProperties.AGE_25, 25) : Blocks.KELP_PLANT.defaultBlockState());
            }
        }

        // --- Ores ----------------------------------------------------------------------------------------------------

        private static Ore ore(Block stone, Block deepslate, int weight, int most) {
            return new Ore(() -> stone, () -> deepslate, null, weight, most);
        }

        private static Ore ore(Supplier<Block> stone, Supplier<Block> deepslate, Rate rate, int weight, int most) {
            return new Ore(stone, deepslate, rate, weight, most);
        }

        /** The deeper, the rarer the metals. */
        private List<Ore> ores() {
            Ore xp = ore(ModBlocks.XP_ORE, ModBlocks.DEEPSLATE_XP_ORE, Rate.XP_ORE, 5, 3), findium = ore(ModBlocks.FINDIUM_ORE, ModBlocks.DEEPSLATE_FINDIUM_ORE, Rate.FINDIUM_ORE, 3 + kind().ordinal(), 2),
                    trixium = ore(ModBlocks.TRIXIUM_ORE, ModBlocks.TRIXIUM_ORE, Rate.TRIXIUM_ORE, 2 + kind().ordinal(), 2);
            Ore gold = ore(Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE, 11, 5), redstone = ore(Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE, 11, 5);
            return switch (kind()) {
                case PLAINS -> List.of(ore(Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE, 28, 8), ore(Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE, 26, 7), redstone, gold, amethyst(14), titane(5), xp);
                case STONE -> List.of(ore(Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE, 16, 8), ore(Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE, 22, 7), redstone, gold, diamond(4), amethyst(18), titane(10), xp, findium);
                case TOXIC -> List.of(ore(Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE, 9, 2), redstone, gold, diamond(9), amethyst(18), titane(16), paladium(3), xp, findium, trixium);
                case AQUATIC -> List.of(ore(Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE, 12, 6), diamond(14), amethyst(14), titane(18), paladium(7), invoker(1), xp, findium, trixium);
                case VOLCANIC -> List.of(gold, diamond(14), titane(18), paladium(11), invoker(2), ore(ModBlocks.GREEN_PALADIUM_ORE, ModBlocks.DEEPSLATE_GREEN_PALADIUM_ORE, Rate.GREEN_PALADIUM_ORE, 3, 1),
                        ore(ModBlocks.ENDIUM_FRAGMENT_ORE, ModBlocks.DEEPSLATE_ENDIUM_FRAGMENT_ORE, Rate.ENDIUM_ORE, 1, 1), xp, findium, trixium);
            };
        }

        private static Ore amethyst(int weight) {
            return ore(ModBlocks.AMETHYST_ORE, ModBlocks.DEEPSLATE_AMETHYST_ORE, Rate.AMETHYST_ORE, weight, 5);
        }

        private static Ore titane(int weight) {
            return ore(ModBlocks.TITANE_ORE, ModBlocks.DEEPSLATE_TITANE_ORE, Rate.TITANE_ORE, weight, 4);
        }

        private static Ore paladium(int weight) {
            return ore(ModBlocks.PALADIUM_ORE, ModBlocks.DEEPSLATE_PALADIUM_ORE, Rate.PALADIUM_ORE, weight, 3);
        }

        private static Ore invoker(int weight) {
            return ore(ModBlocks.INVOKER_ORE, ModBlocks.INVOKER_ORE, Rate.INVOKER_ORE, weight, 1);
        }

        private static Ore diamond(int weight) {
            return ore(Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE, weight, 4);
        }

        /** Veins in the skin of the cavern, where they can be seen: ground, walls and roof. */
        private void veins() {
            List<Ore> ores = ores();
            double all = ores.stream().mapToDouble(Ore::share).sum();
            boolean dark = kind() == Stratum.TOXIC || kind() == Stratum.VOLCANIC;
            for (int i = 0; i < VEINS && all > 0; i++) {
                int at = random.nextInt(256), x = minX + (at & 15), z = minZ + (at >> 4);
                Cavern.Column column = columns[at];
                if (column.way() > 1 + 1.5D / cavern.radius) continue;
                double pick = random.nextDouble() * all;
                Ore chosen = ores.get(0);
                for (Ore ore : ores) {
                    chosen = ore;
                    if ((pick -= ore.share()) < 0) break;
                }
                BlockState state = (dark ? chosen.deepslate : chosen.stone).get().defaultBlockState();
                int y = !column.open() ? kind().floor + 1 + random.nextInt(9) : random.nextInt(3) == 0 ? column.floor() : column.ceiling();
                BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y, z);
                for (int j = 1 + random.nextInt(chosen.most); j > 0; j--) {
                    BlockState old = level.getBlockState(pos);
                    if (mine(pos) && old.isSolidRender(level, pos) && (old.is(BlockTags.OVERWORLD_CARVER_REPLACEABLES) || skin(old))) set(pos, state);
                    pos.move(Direction.getRandom(random));
                }
            }
        }

        private static boolean skin(BlockState state) {
            ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
            return state.is(BlockTags.BASE_STONE_OVERWORLD) || id != null && id.getNamespace().equals(RepalamodMod.MODID) && SKIN.contains(id.getPath());
        }

        // --- The sealed rooms ----------------------------------------------------------------------------------------

        private BlockState brick() {
            return switch (kind()) {
                case PLAINS, STONE -> prop("large_bricks_1", "large_bricks_1", "large_bricks_2");
                case TOXIC -> prop("talikus_jungle_rock_bricks", "talikus_jungle_rock_bricks", "talikus_mossy_jungle_rock_bricks");
                case AQUATIC -> prop("sea_stone_bricks", "sea_stone_bricks", "gilded_sea_stone");
                case VOLCANIC -> prop("vitalys_red_bricks");
            };
        }

        /** A passage, a cracked wall that gives it away, then the room and its chest. */
        private boolean room(Cavern.Room room) {
            Direction side = room.side(), across = side.getClockWise();
            boolean any = false;
            for (int far = room.near(); far <= room.edge() + Cavern.Room.LENGTH; far++) for (int off = -3; off <= 3; off++) {
                int x = cavern.x + side.getStepX() * far + across.getStepX() * off, z = cavern.z + side.getStepZ() * far + across.getStepZ() * off;
                if (x >> 4 != minX >> 4 || z >> 4 != minZ >> 4) continue;
                any = true;
                int beyond = far - room.edge(), half = beyond >= 4 ? 2 : 1, high = beyond >= 4 ? 4 : 3;
                boolean end = beyond == Cavern.Room.LENGTH || beyond == 3;
                for (int up = 0; up <= high + 1; up++) {
                    BlockPos pos = new BlockPos(x, room.floor() + up, z);
                    boolean hollow = up > 0 && up <= high && Math.abs(off) <= half && !(end && (beyond != 3 || Math.abs(off) > 1 || up > 3));
                    if (beyond <= 0) {
                        // still in the cavern: the way is only cleared
                        if (hollow && Math.abs(off) <= 1) set(pos, Blocks.CAVE_AIR.defaultBlockState());
                    } else if (!hollow) {
                        if (Math.abs(off) <= half + 1) set(pos, brick());
                    } else set(pos, (beyond <= 2 ? Blocks.CRACKED_STONE_BRICKS : Blocks.CAVE_AIR).defaultBlockState());
                }
                if (beyond == 7 && off == 0) set(new BlockPos(x, room.floor() + 4, z), Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
                if (beyond == Cavern.Room.LENGTH - 1 && off == 0) set(new BlockPos(x, room.floor() + 1, z), CaveChestBlock.full(kind(), side.getOpposite()));
            }
            return any;
        }

        // --- The biome -----------------------------------------------------------------------------------------------

        private void biome() {
            ChunkAccess chunk = level.getChunk(minX >> 4, minZ >> 4);
            Holder<Biome> own = level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(kind().biome);
            boolean[] inside = new boolean[16];
            for (int i = 0; i < 16; i++) inside[i] = cavern.way(minX + (i & 3) * 4 + 2, minZ + (i >> 2) * 4 + 2) < 1.06D;
            int low = QuartPos.fromBlock(cavern.bottom()), high = QuartPos.fromBlock(cavern.top()), left = QuartPos.fromBlock(minX), front = QuartPos.fromBlock(minZ);
            for (int section = SectionPos.blockToSectionCoord(cavern.bottom()); section <= SectionPos.blockToSectionCoord(cavern.top()); section++) {
                chunk.getSection(chunk.getSectionIndexFromSectionY(section)).fillBiomesFromNoise((x, y, z, sampler) ->
                        y >= low && y <= high && inside[x - left + (z - front) * 4] ? own : chunk.getNoiseBiome(x, y, z), null, left, QuartPos.fromSection(section), front);
            }
        }
    }
}
