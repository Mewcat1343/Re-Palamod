package net.mew.repalamod.content.hub;

import net.mew.repalamod.RepalamodMod;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Tells once, to each new player, which key opens the menu: nothing else in the game does. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Welcome {
    private static final String SEEN = "repalamodWelcomed";

    private Welcome() {}

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (kept.getBoolean(SEEN)) return;
        kept.putBoolean(SEEN, true);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
        player.sendSystemMessage(Component.translatable("message.repalamod.welcome", Component.keybind("key.repalamod.jobs").withStyle(ChatFormatting.YELLOW)).withStyle(ChatFormatting.GOLD));
    }
}
