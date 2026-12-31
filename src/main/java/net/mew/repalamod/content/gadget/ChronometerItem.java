package net.mew.repalamod.content.gadget;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.WeakHashMap;

/** Brings the player who carries it back to the place and the health of five seconds ago. */
public class ChronometerItem extends GadgetItem {
    private static final int SECONDS = 5, COOLDOWN = 1200;

    private record Moment(ResourceKey<Level> dimension, Vec3 position, float health) {}

    private static final Map<ServerPlayer, Deque<Moment>> PAST = new WeakHashMap<>();

    public ChronometerItem(Properties properties) {
        super(properties, COOLDOWN, false, ChronometerItem::rewind);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!(entity instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        Deque<Moment> moments = PAST.computeIfAbsent(player, key -> new ArrayDeque<>());
        moments.addLast(new Moment(level.dimension(), player.position(), player.getHealth()));
        while (moments.size() > SECONDS) moments.removeFirst();
    }

    private static boolean rewind(ServerPlayer player, ItemStack stack) {
        Deque<Moment> moments = PAST.get(player);
        if (moments == null || moments.isEmpty() || moments.getFirst().dimension != player.level().dimension()) return false;
        Moment then = moments.getFirst();
        player.stopRiding();
        player.teleportTo(then.position.x, then.position.y, then.position.z);
        player.resetFallDistance();
        player.setHealth(Math.max(player.getHealth(), then.health));
        moments.clear();
        player.level().playSound(null, player.blockPosition(), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.3F, 1.8F);
        return true;
    }
}
