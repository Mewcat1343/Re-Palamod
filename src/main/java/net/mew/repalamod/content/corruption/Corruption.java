package net.mew.repalamod.content.corruption;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.milestone.Milestones;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.List;
import java.util.function.IntConsumer;

/**
 * How corrupted a player is, from 0 to 100. It rises in the corrupted land, faster under the blows of its monsters, and
 * falls near a gate, elsewhere, or by killing them. At 100 it hurts until it falls again. Death clears it.
 */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Corruption {
    public static final float FULL = 100;
    /** Points each second: 100 in about seven minutes. */
    private static final float RISE = 0.24F, FALL = 1.0F, REST = 2.0F;
    private static final int GATE_REACH = 6;
    private static final String LEVEL = "repalamodCorruption", SENT = "repalamodCorruptionSent", IMMUNE = "repalamodCorruptionImmune";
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

    private static boolean nearGate(Player player) {
        BlockPos feet = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-GATE_REACH, -3, -GATE_REACH), feet.offset(GATE_REACH, 3, GATE_REACH))) if (player.level().getBlockState(pos).is(ModBlocks.CORRUPTED_GATE.get())) return true;
        return false;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player && player.tickCount % 20 == 0) second(player);
    }

    static void second(ServerPlayer player) {
        boolean inside = CorruptedLand.is(player.level()), breathing = player.isAlive() && !player.isCreative() && !player.isSpectator();
        float before = of(player);
        if (!inside || !breathing) {
            if (before > 0) add(player, -FALL);
        } else if (nearGate(player)) {
            add(player, -REST);
        } else if (!immune(player)) {
            add(player, (float) (RISE * exposure(player) * Profiles.server().get(Rate.CORRUPTION)));
        }
        float now = of(player);
        if (inside && breathing && now >= FULL && player.tickCount % 60 == 0) {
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
