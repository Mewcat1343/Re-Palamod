package net.mew.repalamod.client.armor;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.armor.LegendaryArmors;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** With the slime helmet on, the head sticks to a ceiling as long as the jump key is held. Only the client knows that key, and it moves its own player. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, value = Dist.CLIENT)
public final class SlimyCeiling {
    /** Under that, the head touches the ceiling. */
    private static final double REACH = 0.1D, PUSH = 0.1D;
    private static boolean stuck;

    private SlimyCeiling() {}

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof LocalPlayer player)) return;
        boolean before = stuck;
        stuck = player.input.jumping && !player.onGround() && !player.isInWater() && !player.getAbilities().flying && !player.isPassenger()
                && LegendaryArmors.wears(player, EquipmentSlot.HEAD, ModItems.SLIMY_HELMET) && !player.level().noCollision(player, player.getBoundingBox().move(0.0D, REACH, 0.0D));
        if (!stuck) return;
        // against the ceiling, which stops the move: the weight of the next tick is paid in advance
        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x, PUSH, motion.z);
        player.resetFallDistance();
        if (!before) {
            player.playSound(SoundEvents.SLIME_BLOCK_PLACE, 1.0F, 1.0F);
            for (int i = 0; i < 12; i++) player.level().addParticle(ParticleTypes.ITEM_SLIME, player.getRandomX(0.6D), player.getBoundingBox().maxY, player.getRandomZ(0.6D), 0.0D, 0.0D, 0.0D);
        }
    }
}
