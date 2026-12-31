package net.mew.repalamod.content.effect;

import com.mojang.datafixers.util.Pair;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.registry.ModEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;
import java.util.function.Function;

/** The part of the effects of the mod that the server plays. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class EffectEvents {
    private static final String LAG = "repalamod_lag";

    private EffectEvents() {}

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.hasEffect(ModEffects.PARALYSIS.get())) entity.setDeltaMovement(entity.getDeltaMovement().multiply(0, 0, 0));
        if (entity.hasEffect(ModEffects.NO_JUMP.get())) entity.setDeltaMovement(entity.getDeltaMovement().multiply(1, 0, 1));
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || entity.getActiveEffects().isEmpty()) return;
        if (entity instanceof Mob mob && mob.hasEffect(ModEffects.PARALYSIS.get())) {
            mob.getNavigation().stop();
            mob.setTarget(null);
        }
        // sent again now and then: the players who come close have just been told the truth
        if (entity instanceof ServerPlayer player && player.tickCount % 5 == 0 && player.hasEffect(ModEffects.TRUE_INVISIBILITY.get())) wear(player, slot -> ItemStack.EMPTY);
        if (entity instanceof ServerPlayer player) lucky(player);
    }

    private static void lucky(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (player.hasEffect(ModEffects.SUPERMAN.get()) && !player.getAbilities().mayfly) {
            player.getAbilities().mayfly = true;
            player.onUpdateAbilities();
        }
        // the others are only told of the effects when the game is asked to
        if (player.tickCount % 40 == 0 && player.hasEffect(ModEffects.COW.get())) level.getChunkSource().broadcast(player, new ClientboundUpdateMobEffectPacket(player.getId(), new MobEffectInstance(ModEffects.COW.get(), 60)));
        if (player.tickCount % 2 == 0 && player.hasEffect(ModEffects.FIRE_MAN.get())) level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1, player.getZ(), 3, 0.3, 0.6, 0.3, 0.01);
        if (player.tickCount % 4 == 0 && player.onGround() && player.hasEffect(ModEffects.MUSICAL_STEPS.get()) && player.walkDist != player.walkDistO) {
            level.sendParticles(ParticleTypes.NOTE, player.getX(), player.getY() + 0.3, player.getZ(), 1, 0.2, 0, 0.2, 1);
            level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_HARP.value(), SoundSource.PLAYERS, 0.6F, (float) Math.pow(2, (player.getRandom().nextInt(25) - 12) / 12.0));
        }
        if (player.hasEffect(ModEffects.MAGNETIC.get())) for (Entity near : level.getEntities(player, player.getBoundingBox().inflate(5), each -> !(each instanceof Player) && each.isPushable() || each instanceof ItemEntity)) {
            Vec3 way = player.position().subtract(near.position());
            if (way.lengthSqr() > 2) near.push(way.normalize().x * 0.08, 0, way.normalize().z * 0.08);
        }
        if (player.hasEffect(ModEffects.LAG.get())) {
            if (player.tickCount % 40 == 0) player.getPersistentData().put(LAG, at(player.position()));
            if (player.tickCount % 40 == 20 && player.getPersistentData().contains(LAG)) {
                CompoundTag back = player.getPersistentData().getCompound(LAG);
                Vec3 to = new Vec3(back.getDouble("x"), back.getDouble("y"), back.getDouble("z"));
                if (to.distanceToSqr(player.position()) < 400) player.teleportTo(to.x, to.y, to.z);
            }
        }
        if (player.isShiftKeyDown() && player.tickCount % 20 == 0 && player.hasEffect(ModEffects.EXPLOSIVE_SNEAK.get())) level.explode(player, player.getX(), player.getY(), player.getZ(), 2.0F, Level.ExplosionInteraction.MOB);
        if (player.tickCount % 30 == 0 && player.hasEffect(ModEffects.FART.get())) {
            level.sendParticles(ParticleTypes.SNEEZE, player.getX(), player.getY() + 0.7, player.getZ(), 12, 0.2, 0.1, 0.2, 0.02);
            level.playSound(null, player.blockPosition(), SoundEvents.PUFFER_FISH_BLOW_OUT, SoundSource.PLAYERS, 1.0F, 0.5F);
        }
    }

    private static CompoundTag at(Vec3 position) {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("x", position.x);
        tag.putDouble("y", position.y);
        tag.putDouble("z", position.z);
        return tag;
    }

    /** Thirty blocks at the least. */
    @SubscribeEvent
    public static void onHit(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player) || !player.hasEffect(ModEffects.LAUNCHING_HANDS.get()) || player == event.getEntity()) return;
        event.getEntity().setDeltaMovement(0, 2.4D + player.getRandom().nextDouble(), 0);
        event.getEntity().hurtMarked = true;
    }

    @SubscribeEvent
    public static void onEnd(MobEffectEvent.Expired event) {
        if (event.getEffectInstance() != null) end(event.getEntity(), event.getEffectInstance().getEffect());
    }

    @SubscribeEvent
    public static void onRemove(MobEffectEvent.Remove event) {
        end(event.getEntity(), event.getEffect());
    }

    private static void end(LivingEntity entity, MobEffect effect) {
        if (effect == ModEffects.TRUE_INVISIBILITY.get() && entity instanceof ServerPlayer player) wear(player, player::getItemBySlot);
        if (effect == ModEffects.LAG.get()) entity.getPersistentData().remove(LAG);
        if (effect == ModEffects.SUPERMAN.get() && entity instanceof ServerPlayer player && !player.isCreative() && !player.isSpectator()) {
            player.getAbilities().mayfly = player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
    }

    /** What the others see of a player. */
    private static void wear(ServerPlayer player, Function<EquipmentSlot, ItemStack> shown) {
        player.serverLevel().getChunkSource().broadcast(player, new ClientboundSetEquipmentPacket(player.getId(),
                Arrays.stream(EquipmentSlot.values()).map(slot -> Pair.of(slot, shown.apply(slot).copy())).toList()));
    }
}
