package net.mew.repalamod.client.armor;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.armor.AntiqueArmorItem;
import net.mew.repalamod.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.WeakHashMap;

/** The antique armour wakes up when its last piece is put on: a wave climbs from the feet to the head, with its sound. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, value = Dist.CLIENT)
public final class AntiqueAwakening {
    /** Ticks that the wave takes to climb, then that each plate takes to fall into place. */
    static final int CLIMB = 32, LANDING = 10;
    /** Well past the end, horns included. */
    static final int AWAKE = 1000;
    /** What a player already wears when they appear does not wake up again. */
    private static final int ARRIVAL = 20;
    private static final int ASLEEP = Integer.MIN_VALUE;
    /** The tick of its life at which each player has put on the whole set. */
    private static final Map<LivingEntity, Integer> STARTS = new WeakHashMap<>();

    private AntiqueAwakening() {}

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || minecraft.level == null || minecraft.isPaused()) return;
        for (AbstractClientPlayer player : minecraft.level.players()) {
            boolean whole = AntiqueArmorItem.isWhole(player);
            Integer start = STARTS.get(player);
            if (!whole) STARTS.put(player, ASLEEP);
            else if (start == null || start == ASLEEP && player.tickCount < ARRIVAL) STARTS.put(player, -AWAKE);
            else if (start == ASLEEP) {
                STARTS.put(player, player.tickCount);
                minecraft.level.playLocalSound(player.getX(), player.getY(), player.getZ(), ModSounds.ANTIQUE_ARMOR_EQUIP.get(), SoundSource.PLAYERS, 1.0F, 1.0F, false);
            } else if (player.tickCount - start <= CLIMB) ring(player, (player.tickCount - start) / (double) CLIMB);
        }
    }

    private static void ring(AbstractClientPlayer player, double height) {
        for (int i = 0; i < 4; i++) {
            double angle = Math.PI * (i / 2.0D + height * 3.0D), x = Math.cos(angle) * 0.7D, z = Math.sin(angle) * 0.7D;
            player.level().addParticle(i % 2 == 0 ? ParticleTypes.WAX_ON : ParticleTypes.ELECTRIC_SPARK, player.getX() + x, player.getY() + height * player.getBbHeight(), player.getZ() + z, -x * 0.03D, 0.02D, -z * 0.03D);
        }
    }

    /** Ticks since the set is whole, {@link #AWAKE} for those who never woke it up in front of us. */
    static float age(LivingEntity wearer) {
        Integer start = STARTS.get(wearer);
        return start == null || start == ASLEEP ? AWAKE : wearer.tickCount - start + Minecraft.getInstance().getFrameTime();
    }
}
