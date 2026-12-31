package net.mew.repalamod.content.gadget;

import net.mew.repalamod.RepalamodMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Remembers the place where it is used, and brings the player back there five minutes later, wherever they are by then. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public class ChronometerItem extends GadgetItem {
    public static final int DELAY = 5 * 60 * 20;
    /** In the data of the player that death erases: a dead player stays where they come back to life. */
    private static final String DATA = "repalamod_chronometer";
    private static final int WARNING = 10;

    public ChronometerItem(Properties properties) {
        super(properties, DELAY, false, ChronometerItem::start);
    }

    private static boolean start(ServerPlayer player, ItemStack stack) {
        CompoundTag data = new CompoundTag();
        data.putString("Dimension", player.level().dimension().location().toString());
        data.putDouble("X", player.getX());
        data.putDouble("Y", player.getY());
        data.putDouble("Z", player.getZ());
        data.putFloat("Yaw", player.getYRot());
        data.putFloat("Pitch", player.getXRot());
        data.putInt("Left", DELAY);
        player.getPersistentData().put(DATA, data);
        player.displayClientMessage(Component.translatable("message.repalamod.chronometer.start", DELAY / 1200).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.PORTAL_TRIGGER, SoundSource.PLAYERS, 0.3F, 1.8F);
        return true;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player && player.getPersistentData().contains(DATA) && player.isAlive()) count(player, 1);
    }

    /** {@code ticks} more have gone by. */
    public static void count(ServerPlayer player, int ticks) {
        CompoundTag data = player.getPersistentData().getCompound(DATA);
        int left = data.getInt("Left") - ticks;
        data.putInt("Left", left);
        if (left > 0) {
            if (left % 20 == 0 && left <= WARNING * 20) player.displayClientMessage(Component.translatable("message.repalamod.chronometer.soon", left / 20).withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return;
        }
        player.getPersistentData().remove(DATA);
        ServerLevel level = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(data.getString("Dimension"))));
        if (level == null) return;
        player.stopRiding();
        player.teleportTo(level, data.getDouble("X"), data.getDouble("Y"), data.getDouble("Z"), data.getFloat("Yaw"), data.getFloat("Pitch"));
        player.resetFallDistance();
        level.playSound(null, player.blockPosition(), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.3F, 1.8F);
    }
}
