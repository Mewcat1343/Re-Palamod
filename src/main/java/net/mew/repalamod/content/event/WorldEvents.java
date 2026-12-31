package net.mew.repalamod.content.event;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.faction.Faction;
import net.mew.repalamod.content.faction.Factions;
import net.mew.repalamod.content.outpost.OutpostTotemEntity;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * One event at a time in the overworld, announced a minute before. A place is only chosen on natural ground, already in
 * memory, away from claimed land and outposts.
 */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class WorldEvents extends SavedData {
    /** Ticks: the warning, how long an event lasts, and the shortest and longest calm between two of them. */
    static final int WARNING = 1200, LENGTH = 18_000, CALM_MIN = 48_000, CALM_MAX = 96_000;
    private static final int NEAREST = 70, FARTHEST = 170, SEEN_FROM = 600;
    private static final String FILE = "repalamod_events", ARROWS = "↑↗→↘↓↙←↖";
    private static final Map<UUID, ServerBossEvent> BARS = new HashMap<>();

    private long nextAt = -1, startsAt, endsAt;
    @Nullable
    private EventKind kind;
    private BlockPos pos = BlockPos.ZERO;
    private boolean started;

    public static WorldEvents of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(WorldEvents::load, WorldEvents::new, FILE);
    }

    @Nullable
    public EventKind kind() {
        return kind;
    }

    public BlockPos pos() {
        return pos;
    }

    public boolean started() {
        return started;
    }

    // --- The clock ---------------------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.getServer().getTickCount() % 20 == 7) of(event.getServer()).second(event.getServer().overworld());
    }

    private void second(ServerLevel level) {
        long now = level.getGameTime();
        double pace = Profiles.server().is(Toggle.WORLD_EVENTS) ? Profiles.server().get(Rate.WORLD_EVENTS) : 0;
        if (nextAt < 0) calm(level);
        if (kind != null) {
            if (!started && now >= startsAt) begin(level);
            else if (started && now > endsAt + 100) over(level, pos, kind, null);
            else if (started && level.isLoaded(pos) && !level.getBlockState(pos).is(ModBlocks.EVENT_BLOCK.get())) clear(level);
        } else if (pace > 0) {
            // the calm runs at the pace of the profile, and only while somebody is there
            List<ServerPlayer> players = level.players().stream().filter(player -> !player.isSpectator()).toList();
            if (players.isEmpty()) nextAt += 20;
            else nextAt -= Math.round(20 * (pace - 1));
            if (now >= nextAt && !players.isEmpty()) {
                BlockPos place = findPlace(level, players.get(level.random.nextInt(players.size())));
                if (place == null) nextAt = now + 1200;
                else announce(level, EventKind.values()[level.random.nextInt(EventKind.values().length)], place, WARNING);
            }
            setDirty();
        }
        show(level);
    }

    private void calm(ServerLevel level) {
        nextAt = level.getGameTime() + Mth.nextInt(level.random, CALM_MIN, CALM_MAX);
        setDirty();
    }

    void announce(ServerLevel level, EventKind kind, BlockPos place, int warning) {
        this.kind = kind;
        pos = place;
        started = false;
        startsAt = level.getGameTime() + warning;
        endsAt = startsAt + LENGTH;
        setDirty();
        say(level, EventEntity.text(kind.getSerializedName() + ".soon", place.getX(), place.getZ(), Math.max(1, warning / 20)).withStyle(ChatFormatting.GOLD));
        for (ServerPlayer player : level.players()) player.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 1.0F, 0.8F);
    }

    /** Waits for somebody to be near enough, so that no land has to be loaded. */
    void begin(ServerLevel level) {
        if (level.getGameTime() > endsAt) {
            clear(level);
            return;
        }
        if (!level.isLoaded(pos) || !level.isPositionEntityTicking(pos)) return;
        BlockPos ground = surface(level, pos.getX(), pos.getZ());
        if (kind == EventKind.METEOR) {
            crash(level, ground, level.random);
            ground = ground.below(2);
        }
        pos = ground;
        level.setBlock(ground, ModBlocks.EVENT_BLOCK.get().defaultBlockState().setValue(EventBlock.KIND, kind), Block.UPDATE_ALL);
        if (level.getBlockEntity(ground) instanceof EventEntity place) place.lasts(endsAt);
        started = true;
        setDirty();
        level.playSound(null, ground, kind == EventKind.METEOR ? SoundEvents.GENERIC_EXPLODE : SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.AMBIENT, 8.0F, 0.7F);
        say(level, EventEntity.text(kind.getSerializedName() + ".now", ground.getX(), ground.getZ()).withStyle(ChatFormatting.GOLD));
    }

    /** Said by the block when it is won or too old. */
    void over(ServerLevel level, BlockPos where, EventKind what, @Nullable String winner) {
        if (winner != null) say(level, EventEntity.text(what.getSerializedName() + ".won", winner).withStyle(ChatFormatting.GREEN));
        else say(level, EventEntity.text("over").withStyle(ChatFormatting.GRAY));
        if (where.equals(pos)) clear(level);
    }

    private void clear(ServerLevel level) {
        kind = null;
        started = false;
        calm(level);
        show(level);
    }

    /** Whether this place belongs to the event of the moment. */
    boolean holds(BlockPos where) {
        return kind != null && started && where.equals(pos);
    }

    private static void say(ServerLevel level, Component message) {
        level.players().forEach(player -> player.sendSystemMessage(message));
    }

    // --- The place -----------------------------------------------------------------------------------------------------

    private static BlockPos surface(ServerLevel level, int x, int z) {
        return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }

    private static boolean natural(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.TERRACOTTA) || state.is(BlockTags.SNOW) || state.is(Tags.Blocks.GRAVEL) || state.is(Tags.Blocks.SANDSTONE);
    }

    @Nullable
    private static BlockPos findPlace(ServerLevel level, ServerPlayer around) {
        RandomSource random = level.random;
        for (int attempt = 0; attempt < 300; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2, distance = Mth.nextDouble(random, NEAREST, FARTHEST);
            int x = around.getBlockX() + (int) (Math.cos(angle) * distance), z = around.getBlockZ() + (int) (Math.sin(angle) * distance);
            if (level.isLoaded(new BlockPos(x, 64, z)) && suits(level, x, z)) return surface(level, x, z);
        }
        return null;
    }

    /** Flat, dry, and only natural ground for eight blocks around: nobody built there. */
    static boolean suits(ServerLevel level, int x, int z) {
        BlockPos middle = surface(level, x, z);
        if (middle.getY() < level.getSeaLevel() || !level.getWorldBorder().isWithinBounds(middle) || OutpostTotemEntity.near(level, middle, 40)) return false;
        for (int dx = -8; dx <= 8; dx += 2) {
            for (int dz = -8; dz <= 8; dz += 2) {
                if (!level.isLoaded(middle.offset(dx, 0, dz))) return false;
                BlockPos ground = surface(level, x + dx, z + dz).below();
                if (Math.abs(dx) <= 4 && Math.abs(dz) <= 4 && Math.abs(ground.getY() + 1 - middle.getY()) > 2 || !natural(level.getBlockState(ground))) return false;
            }
        }
        if (!Profiles.server().is(Toggle.FACTIONS)) return true;
        Factions factions = Factions.of(level.getServer());
        for (int dx = -16; dx <= 16; dx += 16) for (int dz = -16; dz <= 16; dz += 16) if (factions.at(Faction.Claim.of(level, middle.offset(dx, 0, dz))) != null) return false;
        return true;
    }

    /** A bowl dug in natural ground only, and a ball of burnt rock and ores in it. */
    static void crash(ServerLevel level, BlockPos ground, RandomSource random) {
        level.explode(null, ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, 4.0F, Level.ExplosionInteraction.NONE);
        for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-5, -4, -5), ground.offset(5, 3, 5))) {
            double distance = Math.sqrt(pos.distSqr(ground));
            BlockState state = level.getBlockState(pos);
            if (distance > 5.2 + random.nextDouble() * 0.6 || !natural(state) && !state.canBeReplaced() || state.hasBlockEntity()) continue;
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        BlockPos core = ground.below(2);
        BlockState[] ores = {ModBlocks.AMETHYST_ORE.get().defaultBlockState(), ModBlocks.TITANE_ORE.get().defaultBlockState(), ModBlocks.PALADIUM_ORE.get().defaultBlockState()};
        for (BlockPos pos : BlockPos.betweenClosed(core.offset(-3, -2, -3), core.offset(3, 3, 3))) {
            if (Math.sqrt(pos.distSqr(core)) > 2.4 + random.nextDouble() * 0.6 || level.getBlockState(pos).hasBlockEntity() || !natural(level.getBlockState(pos)) && !level.getBlockState(pos).canBeReplaced()) continue;
            int roll = random.nextInt(20);
            level.setBlock(pos, roll < 5 ? ores[roll < 2 ? 0 : roll < 4 ? 1 : 2] : (roll < 10 ? Blocks.MAGMA_BLOCK : roll < 16 ? Blocks.BLACKSTONE : Blocks.SMOOTH_BASALT).defaultBlockState(), Block.UPDATE_ALL);
        }
        level.sendParticles(ParticleTypes.LAVA, ground.getX() + 0.5, ground.getY() + 1, ground.getZ() + 0.5, 60, 2, 1, 2, 0);
    }

    // --- The bar -------------------------------------------------------------------------------------------------------

    /** Each player reads the distance and the way from where they stand. */
    private void show(ServerLevel level) {
        if (kind == null && BARS.isEmpty()) return;
        long now = level.getGameTime();
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            double dx = pos.getX() + 0.5 - player.getX(), dz = pos.getZ() + 0.5 - player.getZ(), distance = Math.hypot(dx, dz);
            if (kind == null || player.level() != level || distance > SEEN_FROM) {
                hide(player.getUUID());
                continue;
            }
            ServerBossEvent bar = BARS.computeIfAbsent(player.getUUID(), id -> new ServerBossEvent(Component.empty(), kind.color, BossEvent.BossBarOverlay.PROGRESS));
            int turn = Math.floorMod(Math.round((Math.toDegrees(Math.atan2(-dx, dz)) - player.getYRot()) / 45.0D), 8);
            Component name = Component.translatable("event.repalamod." + kind.getSerializedName());
            bar.setColor(kind.color);
            bar.setName(started ? EventEntity.text("bar", name, (int) distance, String.valueOf(ARROWS.charAt(turn))) : EventEntity.text("bar.soon", name, Math.max(0, (startsAt - now) / 20)));
            bar.setProgress(Mth.clamp(started ? (endsAt - now) / (float) LENGTH : (startsAt - now) / (float) WARNING, 0, 1));
            bar.addPlayer(player);
        }
    }

    private static void hide(UUID id) {
        ServerBossEvent bar = BARS.remove(id);
        if (bar != null) bar.removeAllPlayers();
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        hide(event.getEntity().getUUID());
    }

    /** Last of all: a death that something else prevented does not count. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer dead) || !(event.getSource().getEntity() instanceof ServerPlayer killer) || !(dead.level() instanceof ServerLevel level)) return;
        WorldEvents events = of(dead.server);
        if (events.kind == EventKind.EGG && events.started && level == dead.server.overworld() && level.isLoaded(events.pos) && level.getBlockEntity(events.pos) instanceof EventEntity place) place.fell(level, dead, killer);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        BARS.clear();
    }

    // --- /event ----------------------------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("event").executes(context -> {
            WorldEvents events = of(context.getSource().getServer());
            context.getSource().sendSuccess(() -> events.kind == null ? EventEntity.text("none")
                    : EventEntity.text("where", Component.translatable("event.repalamod." + events.kind.getSerializedName()), events.pos.getX(), events.pos.getZ()), false);
            return events.kind == null ? 0 : 1;
        });
        root.then(Commands.literal("start").requires(source -> source.hasPermission(2)).then(Commands.argument("kind", StringArgumentType.word())
                .suggests((context, builder) -> {
                    Arrays.stream(EventKind.values()).map(EventKind::getSerializedName).forEach(builder::suggest);
                    return builder.buildFuture();
                }).executes(context -> {
                    WorldEvents events = of(context.getSource().getServer());
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    EventKind kind = EventKind.byName(StringArgumentType.getString(context, "kind"));
                    ServerLevel level = context.getSource().getServer().overworld();
                    BlockPos place = kind == null || events.kind != null || player.level() != level ? null : findPlace(level, player);
                    if (place == null) {
                        context.getSource().sendFailure(EventEntity.text("refused"));
                        return 0;
                    }
                    events.announce(level, kind, place, 200);
                    return 1;
                })));
        root.then(Commands.literal("stop").requires(source -> source.hasPermission(2)).executes(context -> {
            WorldEvents events = of(context.getSource().getServer());
            ServerLevel level = context.getSource().getServer().overworld();
            if (events.kind == null) return 0;
            // far from everybody, the block goes away by itself once its land is loaded
            if (events.started && level.isLoaded(events.pos) && level.getBlockEntity(events.pos) instanceof EventEntity place) place.stop(level);
            events.over(level, events.pos, events.kind, null);
            return 1;
        }));
        event.getDispatcher().register(root);
    }

    // --- Saved -----------------------------------------------------------------------------------------------------------

    public static WorldEvents load(CompoundTag tag) {
        WorldEvents events = new WorldEvents();
        events.nextAt = tag.getLong("NextAt");
        events.kind = EventKind.byName(tag.getString("Kind"));
        events.pos = BlockPos.of(tag.getLong("Pos"));
        events.started = tag.getBoolean("Started");
        events.startsAt = tag.getLong("StartsAt");
        events.endsAt = tag.getLong("EndsAt");
        return events;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLong("NextAt", nextAt);
        if (kind != null) tag.putString("Kind", kind.getSerializedName());
        tag.putLong("Pos", pos.asLong());
        tag.putBoolean("Started", started);
        tag.putLong("StartsAt", startsAt);
        tag.putLong("EndsAt", endsAt);
        return tag;
    }
}
