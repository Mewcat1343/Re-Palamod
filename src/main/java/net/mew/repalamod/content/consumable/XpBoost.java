package net.mew.repalamod.content.consumable;

import net.mew.repalamod.RepalamodMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Multiplies the experience of the orbs a player picks up, for a while. Lost on death, like a potion. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class XpBoost {
    private static final String FACTOR = "repalamod_xp_factor", UNTIL = "repalamod_xp_until";

    private XpBoost() {}

    public static void give(ServerPlayer player, int factor, int minutes) {
        CompoundTag data = player.getPersistentData();
        data.putInt(FACTOR, factor);
        data.putLong(UNTIL, player.level().getGameTime() + minutes * 1200L);
        player.displayClientMessage(Component.translatable("message.repalamod.xp_boost", factor, minutes), true);
    }

    public static int factor(Player player) {
        CompoundTag data = player.getPersistentData();
        return player.level().getGameTime() < data.getLong(UNTIL) ? Math.max(1, data.getInt(FACTOR)) : 1;
    }

    /** Orbs only: experience given by commands or by the mod's bottles is not multiplied. */
    @SubscribeEvent
    public static void onPickup(PlayerXpEvent.PickupXp event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide) event.getOrb().value *= factor(player);
    }
}
