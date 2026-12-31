package net.mew.repalamod.content.corruption;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.milestone.Milestones;
import net.mew.repalamod.content.travel.GateWorld;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.List;
import java.util.function.IntConsumer;

/**
 * An event of the overworld, switched on and off in the config panel. While it lasts, the night air corrupts those who
 * stay under the sky and part of the monsters come corrupted.
 *
 * <p>How corrupted a player is goes from 0 to 100. It rises in that air and under the blows of these monsters, and falls
 * by day, under a roof, or by killing them. At 100 it hurts until it falls again. Death clears it.
 */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Corruption {
    public static final float FULL = 100;
    /** Points each second: 100 in about seven minutes. */
    private static final float RISE = 0.24F, FALL = 1.0F;
    /** The share of zombies, skeletons and slimes that come corrupted. */
    private static final float TURNED = 0.35F;
    private static final String LEVEL = "repalamodCorruption", SENT = "repalamodCorruptionSent", IMMUNE = "repalamodCorruptionImmune", OLD_LAND = "repalamodCorruptedBack";
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, RepalamodMod.id("corruption"));

    /** Sets the edges of the screen. Given by the client. */
    public static IntConsumer onLevel = level -> { };

    public record Shown(int level) {
        public Shown(FriendlyByteBuf buffer) {
            this(buffer.readVarInt());
        }

        public void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(level);
        }
    }

    private Corruption() {}

    /** Whether the event is going on there. */
    public static boolean active(Level level) {
        return level.dimension() == Level.OVERWORLD && Profiles.of(level).is(Toggle.CORRUPTION);
    }

    private static boolean badAir(ServerPlayer player) {
        // any roof will do, glass too
        return active(player.level()) && player.level().isNight() && player.getEyeY() >= player.level().getHeight(Heightmap.Types.MOTION_BLOCKING, player.getBlockX(), player.getBlockZ());
    }

    public static float of(Player player) {
        return player.getPersistentData().getFloat(LEVEL);
    }

    public static void add(Player player, float points) {
        player.getPersistentData().putFloat(LEVEL, Math.max(0, Math.min(FULL, of(player) + points)));
    }

    /** The immunity potion: the air does nothing for a while, and part of the harm is undone. */
    public static void protect(ServerPlayer player, int seconds) {
        player.getPersistentData().putLong(IMMUNE, player.level().getGameTime() + seconds * 20L);
        add(player, -40);
        player.displayClientMessage(Component.translatable("corruption.repalamod.immune", seconds / 60).withStyle(ChatFormatting.AQUA), true);
    }

    public static boolean immune(Player player) {
        return player.level().getGameTime() < player.getPersistentData().getLong(IMMUNE);
    }

    /** Each piece of symbiotic armour keeps a fifth of the air out. */
    private static float exposure(Player player) {
        long pieces = 0;
        for (ItemStack stack : player.getArmorSlots()) {
            if (List.of(ModItems.SYMBIOTIC_ARMOR_HELMET, ModItems.SYMBIOTIC_ARMOR_CHESTPLATE, ModItems.SYMBIOTIC_ARMOR_LEGGINGS, ModItems.SYMBIOTIC_ARMOR_BOOTS).stream().anyMatch(item -> stack.is(item.get()))) pieces++;
        }
        return 1 - 0.2F * pieces;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player && player.tickCount % 20 == 0) second(player);
    }

    static void second(ServerPlayer player) {
        boolean inside = badAir(player), breathing = player.isAlive() && !player.isCreative() && !player.isSpectator();
        float before = of(player);
        if (!inside || !breathing) {
            if (before > 0) add(player, -FALL);
        } else if (!immune(player)) {
            add(player, (float) (RISE * exposure(player) * Profiles.server().get(Rate.CORRUPTION)));
        }
        float now = of(player);
        if (active(player.level()) && breathing && now >= FULL && player.tickCount % 60 == 0) {
            player.hurt(new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE)), 2);
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0, false, true));
            if (player.isAlive()) Milestones.reach(player, "corrupted");
        }
        for (int step : new int[] {50, 80, 100}) if (inside && before < step && now >= step) player.displayClientMessage(Component.translatable("corruption.repalamod.warning." + step).withStyle(ChatFormatting.DARK_PURPLE), true);
        CompoundTag data = player.getPersistentData();
        if ((int) now != data.getInt(SENT) || player.tickCount % 200 == 0 && now > 0) {
            data.putInt(SENT, (int) now);
            RepalamodMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), new Shown((int) now));
        }
    }

    /** Only the monsters the night brings by itself: spawners and eggs give what they promise. */
    @SubscribeEvent
    public static void onSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (event.getSpawnType() != MobSpawnType.NATURAL || !(event.getLevel() instanceof ServerLevel level) || !active(level)) return;
        EntityType<?> usual = event.getEntity().getType();
        EntityType<? extends Mob> turned = usual == EntityType.ZOMBIE ? ModEntities.CORRUPTED_ZOMBIE.get() : usual == EntityType.SKELETON ? ModEntities.CORRUPTED_SKELETON.get() : usual == EntityType.SLIME ? ModEntities.CORRUPTED_SLIME.get() : null;
        if (turned == null || level.random.nextFloat() >= TURNED) return;
        event.setSpawnCancelled(true);
        turned.spawn(level, BlockPos.containing(event.getX(), event.getY(), event.getZ()), MobSpawnType.EVENT);
    }

    /** Before 0.19.3 the corruption was a land of its own. Who logged out there wakes up at the same place of the overworld: in rock, or in the air. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        CompoundTag kept = event.getEntity().getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!(event.getEntity() instanceof ServerPlayer player) || !kept.contains(OLD_LAND)) return;
        kept.remove(OLD_LAND);
        ServerLevel level = player.serverLevel();
        if (level.dimension() == Level.OVERWORLD && (!level.noCollision(player) || level.noCollision(player, player.getBoundingBox().expandTowards(0, -4, 0)))) {
            Vec3 ground = GateWorld.surface(level, player.blockPosition());
            player.teleportTo(ground.x, ground.y, ground.z);
        }
    }

    static boolean corrupted(LivingEntity entity) {
        return entity instanceof CorruptedMonster;
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getSource().getEntity() instanceof LivingEntity attacker && corrupted(attacker) && !immune(player)) add(player, 3 * exposure(player));
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (corrupted(event.getEntity()) && event.getSource().getEntity() instanceof ServerPlayer player) add(player, -4);
    }
}
