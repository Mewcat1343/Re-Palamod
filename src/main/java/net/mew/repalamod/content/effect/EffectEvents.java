package net.mew.repalamod.content.effect;

import com.mojang.datafixers.util.Pair;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.registry.ModEffects;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;
import java.util.function.Function;

/** The part of the effects of the mod that the server plays. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class EffectEvents {
    private EffectEvents() {}

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.hasEffect(ModEffects.PARALYSIS.get())) entity.setDeltaMovement(entity.getDeltaMovement().multiply(0, 0, 0));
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
    }

    /** What the others see of a player. */
    private static void wear(ServerPlayer player, Function<EquipmentSlot, ItemStack> shown) {
        player.serverLevel().getChunkSource().broadcast(player, new ClientboundSetEquipmentPacket(player.getId(),
                Arrays.stream(EquipmentSlot.values()).map(slot -> Pair.of(slot, shown.apply(slot).copy())).toList()));
    }
}
