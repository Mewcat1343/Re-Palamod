package net.mew.repalamod.content.corruption;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.milestone.Milestones;
import net.mew.repalamod.content.travel.GateWorld;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;

/**
 * An event of the overworld, switched on and off by a setting. The corruption comes from a block, which appears very
 * rarely in the far corners of the world, and spreads from it: see {@link CorruptedZones}.
 *
 * <p>Its land hurts whoever walks on it without the symbiotic armour, and breeds corrupted monsters. Who dies there
 * comes back stained, until purifite is used on them.
 */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Corruption {
    public static final float FULL = 100;
    /** Points each second, for the edges of the screen: they close in ten seconds. */
    private static final float RISE = 10, FALL = 5;
    private static final int MOST_MONSTERS = 10;
    private static final String LEVEL = "repalamodCorruption", SENT = "repalamodCorruptionSent", IMMUNE = "repalamodCorruptionImmune", OLD_LAND = "repalamodCorruptedBack", STAINED = "repalamodStained";
    /** What its land becomes: see {@link CorruptedZones}. */
    public static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, RepalamodMod.id("corrupted_land"));
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, RepalamodMod.id("corruption"));

    /** Sets the edges of the screen, and who is stained. Given by the client. */
    public static IntConsumer onLevel = level -> { };
    public static BiConsumer<UUID, Boolean> onStain = (player, stained) -> { };

    public record Shown(int level) {
        public Shown(FriendlyByteBuf buffer) {
            this(buffer.readVarInt());
        }

        public void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(level);
        }
    }

    public record Stain(UUID player, boolean on) {
        public Stain(FriendlyByteBuf buffer) {
            this(buffer.readUUID(), buffer.readBoolean());
        }

        public void write(FriendlyByteBuf buffer) {
            buffer.writeUUID(player);
            buffer.writeBoolean(on);
        }
    }

    private Corruption() {}

    /** Whether the event is going on there. */
    public static boolean active(Level level) {
        return level.dimension() == Level.OVERWORLD && Profiles.of(level).is(Toggle.CORRUPTION);
    }

    /** On the corrupted ground, or in the air above it. Deep caves are safe. */
    public static boolean onCorruptedLand(ServerPlayer player) {
        return active(player.level()) && land(player.serverLevel(), player.getX(), player.getEyeY(), player.getZ());
    }

    private static boolean land(ServerLevel level, double x, double y, double z) {
        if (!CorruptedZones.of(level).inside(x, z)) return false;
        LevelChunk chunk = level.getChunkSource().getChunkNow(Mth.floor(x) >> 4, Mth.floor(z) >> 4);
        return chunk != null && y >= CorruptedZones.bottom(chunk);
    }

    public static float of(Player player) {
        return player.getPersistentData().getFloat(LEVEL);
    }

    public static void add(Player player, float points) {
        player.getPersistentData().putFloat(LEVEL, Math.max(0, Math.min(FULL, of(player) + points)));
    }

    /** The immunity potion: that land does nothing for a while. */
    public static void protect(ServerPlayer player, int seconds) {
        player.getPersistentData().putLong(IMMUNE, player.level().getGameTime() + seconds * 20L);
        add(player, -FULL);
        player.displayClientMessage(Component.translatable("corruption.repalamod.immune", seconds / 60).withStyle(ChatFormatting.AQUA), true);
    }

    public static boolean immune(Player player) {
        return player.level().getGameTime() < player.getPersistentData().getLong(IMMUNE);
    }

    /** Each piece of symbiotic armour keeps a quarter of the harm out: the whole set is safe. */
    private static float exposure(Player player) {
        long pieces = 0;
        for (ItemStack stack : player.getArmorSlots()) {
            if (List.of(ModItems.SYMBIOTIC_ARMOR_HELMET, ModItems.SYMBIOTIC_ARMOR_CHESTPLATE, ModItems.SYMBIOTIC_ARMOR_LEGGINGS, ModItems.SYMBIOTIC_ARMOR_BOOTS).stream().anyMatch(item -> stack.is(item.get()))) pieces++;
        }
        return 1 - 0.25F * pieces;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player && player.tickCount % 20 == 0) second(player);
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) CorruptedZones.of(level).tick(level);
    }

    @SubscribeEvent
    public static void onChunk(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD && event.getChunk() instanceof LevelChunk) level.getServer().tell(new TickTask(level.getServer().getTickCount() + 1, () -> CorruptedZones.of(level).catchUp(event.getChunk().getPos())));
    }

    static void second(ServerPlayer player) {
        boolean inside = onCorruptedLand(player) && player.isAlive() && !player.isCreative() && !player.isSpectator() && !immune(player);
        float harm = inside ? exposure(player) : 0, before = of(player);
        add(player, harm > 0 ? RISE * harm : -FALL);
        if (harm > 0) {
            if (before == 0) player.displayClientMessage(Component.translatable("corruption.repalamod.enter").withStyle(ChatFormatting.DARK_PURPLE), true);
            if (player.tickCount % 40 == 0) player.hurt(new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE)), 2 * harm);
            if (player.isAlive() && of(player) >= FULL) Milestones.reach(player, "corrupted");
        }
        if (player.tickCount % 100 == 0 && active(player.level())) breed(player);
        int now = (int) of(player);
        CompoundTag data = player.getPersistentData();
        if (now != data.getInt(SENT) || player.tickCount % 200 == 0 && now > 0) {
            data.putInt(SENT, now);
            RepalamodMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), new Shown(now));
        }
    }

    /** Monsters come by day too, on that land and nowhere else. */
    private static void breed(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        if (level.getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(48), monster -> monster instanceof CorruptedMonster).size() >= MOST_MONSTERS) return;
        for (int i = 0; i < 4; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2, far = 14 + level.random.nextInt(18);
            BlockPos at = ground(level, BlockPos.containing(player.getX() + Math.cos(angle) * far, 0, player.getZ() + Math.sin(angle) * far));
            if (at == null || Math.abs(at.getY() - player.getY()) > 20) continue;
            List.of(ModEntities.CORRUPTED_ZOMBIE, ModEntities.CORRUPTED_ZOMBIE, ModEntities.CORRUPTED_SKELETON, ModEntities.CORRUPTED_SLIME).get(level.random.nextInt(4)).get().spawn(level, at, MobSpawnType.EVENT);
        }
    }

    /** The lowest corrupted block of the column with room above it, or null: under the trees, not on them. */
    @Nullable
    private static BlockPos ground(ServerLevel level, BlockPos column) {
        if (!level.isLoaded(column) || !CorruptedZones.of(level).inside(column.getX() + 0.5, column.getZ() + 0.5)) return null;
        BlockPos found = null;
        int low = Math.max(level.getMinBuildHeight() + 1, CorruptedZones.bottom(level.getChunkAt(column)));
        for (BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column); at.getY() >= low; at = at.below()) {
            if (level.getBlockState(at.below()).is(ModBlocks.CORRUPTED_BLOCK.get()) && level.isEmptyBlock(at) && level.isEmptyBlock(at.above())) found = at;
        }
        return found;
    }

    /** Only the monsters the night brings by itself: spawners and eggs give what they promise. */
    @SubscribeEvent
    public static void onSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (event.getSpawnType() != MobSpawnType.NATURAL || !(event.getLevel() instanceof ServerLevel level)) return;
        if (!active(level) || !land(level, event.getX(), event.getY(), event.getZ())) {
            // the edge of a biome is never sharp: those that would come beside the land do not
            if (event.getEntity() instanceof CorruptedMonster) event.setSpawnCancelled(true);
            return;
        }
        EntityType<?> usual = event.getEntity().getType();
        EntityType<? extends Mob> turned = usual == EntityType.ZOMBIE ? ModEntities.CORRUPTED_ZOMBIE.get() : usual == EntityType.SKELETON ? ModEntities.CORRUPTED_SKELETON.get() : usual == EntityType.SLIME ? ModEntities.CORRUPTED_SLIME.get() : null;
        if (turned == null) return;
        event.setSpawnCancelled(true);
        turned.spawn(level, BlockPos.containing(event.getX(), event.getY(), event.getZ()), MobSpawnType.EVENT);
    }

    public static boolean stained(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(STAINED);
    }

    public static void stain(ServerPlayer player, boolean on) {
        CompoundTag data = player.getPersistentData(), kept = data.getCompound(Player.PERSISTED_NBT_TAG);
        kept.putBoolean(STAINED, on);
        data.put(Player.PERSISTED_NBT_TAG, kept);
        RepalamodMod.PACKET_HANDLER.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new Stain(player.getUUID(), on));
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && (event.getSource().is(DAMAGE) || onCorruptedLand(player))) stain(player, true);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && stained(player)) {
            stain(player, true);
            player.displayClientMessage(Component.translatable("corruption.repalamod.stained").withStyle(ChatFormatting.DARK_PURPLE), false);
        }
    }

    @SubscribeEvent
    public static void onTracked(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer seen && event.getEntity() instanceof ServerPlayer player) RepalamodMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), new Stain(seen.getUUID(), stained(seen)));
    }

    /** A right click on a stained player cleans them too. */
    @SubscribeEvent
    public static void onClick(PlayerInteractEvent.EntityInteract event) {
        ItemStack held = event.getItemStack();
        if (PurificationEntity.points(held) == 0 || !(event.getTarget() instanceof ServerPlayer other) || !stained(other)) return;
        clean(other);
        if (!event.getEntity().getAbilities().instabuild) held.shrink(1);
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    /** False when there is nothing to remove. */
    public static boolean clean(ServerPlayer player) {
        if (!stained(player)) return false;
        stain(player, false);
        player.displayClientMessage(Component.translatable("corruption.repalamod.cleaned").withStyle(ChatFormatting.AQUA), true);
        player.serverLevel().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(), 30, 0.3, 0.6, 0.3, 0.05);
        return true;
    }

    /** /corruption: where it is, and for the operators to start one or to end them all. */
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("corruption").requires(source -> source.hasPermission(2)).executes(context -> {
            CorruptedZones zones = CorruptedZones.of(context.getSource().getServer().overworld());
            if (zones.zones().isEmpty()) context.getSource().sendSuccess(() -> Component.translatable("corruption.repalamod.none"), false);
            for (CorruptedZones.Zone zone : zones.zones()) context.getSource().sendSuccess(() -> Component.translatable("corruption.repalamod.zone", zone.x, zone.z, zone.radius()), false);
            return zones.zones().size();
        }).then(Commands.literal("start").executes(context -> {
            ServerLevel level = context.getSource().getServer().overworld();
            if (!active(level)) {
                context.getSource().sendFailure(Component.translatable("corruption.repalamod.off"));
                return 0;
            }
            CorruptedZones.of(level).start(BlockPos.containing(context.getSource().getPosition()));
            return 1;
        })).then(Commands.literal("stop").executes(context -> {
            CorruptedZones zones = CorruptedZones.of(context.getSource().getServer().overworld());
            zones.zones().forEach(zone -> zone.purify(CorruptedZones.MOST_PURITY));
            return zones.zones().size();
        })));
    }

    /** Before 0.19.3 the corruption was a land of its own. Who logged out there wakes up at the same place of the overworld: in rock, or in the air. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        CompoundTag kept = event.getEntity().getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (event.getEntity() instanceof ServerPlayer joined && stained(joined)) stain(joined, true);
        if (!(event.getEntity() instanceof ServerPlayer player) || !kept.contains(OLD_LAND)) return;
        kept.remove(OLD_LAND);
        ServerLevel level = player.serverLevel();
        if (level.dimension() == Level.OVERWORLD && (!level.noCollision(player) || level.noCollision(player, player.getBoundingBox().expandTowards(0, -4, 0)))) {
            Vec3 ground = GateWorld.surface(level, player.blockPosition());
            player.teleportTo(ground.x, ground.y, ground.z);
        }
    }
}
