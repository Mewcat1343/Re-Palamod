package net.mew.repalamod.content.travel;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Two players who hurt each other are fighting for a while: no command takes them away, and leaving the game kills them
 * where they stand.
 */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Combat {
    public static final int SECONDS = 15;
    /** The seconds left to each fighter. */
    private static final Map<UUID, Integer> FIGHTERS = new HashMap<>();

    private Combat() {}

    public static boolean fights(ServerPlayer player) {
        return FIGHTERS.containsKey(player.getUUID());
    }

    /** True, and says so, when the player has to stay. */
    public static boolean holds(ServerPlayer player) {
        if (!fights(player)) return false;
        player.displayClientMessage(Component.translatable("travel.repalamod.fighting", FIGHTERS.get(player.getUUID())).withStyle(ChatFormatting.RED), false);
        return true;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer victim) || !(event.getSource().getEntity() instanceof ServerPlayer attacker) || victim == attacker || event.getAmount() <= 0) return;
        if (!Profiles.server().is(Toggle.COMBAT_MODE) || attacker.isCreative()) return;
        FIGHTERS.put(victim.getUUID(), SECONDS);
        FIGHTERS.put(attacker.getUUID(), SECONDS);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !FIGHTERS.isEmpty() && event.getServer().getTickCount() % 20 == 0) second(event.getServer());
    }

    static void second(MinecraftServer server) {
        FIGHTERS.entrySet().removeIf(entry -> {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            int left = entry.getValue() - 1;
            if (player != null) {
                player.displayClientMessage(left > 0 ? Component.translatable("travel.repalamod.fight", left).withStyle(ChatFormatting.RED)
                        : Component.translatable("travel.repalamod.fight_over").withStyle(ChatFormatting.GREEN), true);
            }
            entry.setValue(left);
            return left <= 0;
        });
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        FIGHTERS.remove(event.getEntity().getUUID());
    }

    /** Not when the server closes: nobody chose to flee. */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !fights(player)) return;
        FIGHTERS.remove(player.getUUID());
        if (!player.server.isRunning() || !player.isAlive()) return;
        player.server.getPlayerList().broadcastSystemMessage(Component.translatable("travel.repalamod.fled", player.getDisplayName()).withStyle(ChatFormatting.RED), false);
        player.kill();
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        FIGHTERS.clear();
    }
}
