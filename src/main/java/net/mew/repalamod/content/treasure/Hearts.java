package net.mew.repalamod.content.treasure;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/** An endium heart adds one heart for good, five times at most. The count survives death. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Hearts {
    public static final int MAX = 5;
    private static final String COUNT = "repalamod_hearts";
    private static final UUID BONUS = UUID.fromString("6f0d3a0e-8a0c-4d0e-9b0a-2f6a1c7d5e31");

    private Hearts() {}

    public static int count(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getInt(COUNT);
    }

    public static boolean eat(ServerPlayer player, ItemStack stack) {
        int count = count(player);
        if (count >= MAX || !Profiles.server().is(Toggle.HEARTS)) {
            player.displayClientMessage(Component.translatable(count >= MAX ? "message.repalamod.heart.max" : "message.repalamod.disabled"), true);
            return false;
        }
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        kept.putInt(COUNT, count + 1);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
        apply(player);
        player.heal(player.getMaxHealth());
        player.displayClientMessage(Component.translatable("message.repalamod.heart", count + 1, MAX), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.6F);
        return true;
    }

    private static void apply(Player player) {
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health == null || player.level().isClientSide) return;
        health.removeModifier(BONUS);
        int count = Profiles.server().is(Toggle.HEARTS) ? count(player) : 0;
        if (count > 0) health.addTransientModifier(new AttributeModifier(BONUS, "Endium hearts", 2.0D * count, AttributeModifier.Operation.ADDITION));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        apply(event.getEntity());
    }

    /** Health is given back after the bonus, or the new body would start with some empty hearts. */
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        apply(event.getEntity());
        if (!event.isEndConquered()) event.getEntity().setHealth(event.getEntity().getMaxHealth());
    }
}
