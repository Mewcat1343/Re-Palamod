package net.mew.repalamod.procedures;

import net.mew.repalamod.init.RepalamodModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "repalamod")
public final class ArmorEffects {
    private static final int INTERVAL = 20;
    private static final int DURATION = 400;

    private ArmorEffects() {}

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % INTERVAL != 0) return;

        apply(player, EquipmentSlot.HEAD, MobEffects.NIGHT_VISION, 1, "repalamod_helmet_night_vision",
                RepalamodModItems.PALADIUM_HELMET.get(),
                RepalamodModItems.GREEN_PALADIUM_HELMET.get());

        apply(player, EquipmentSlot.LEGS, MobEffects.DIG_SPEED, 1, "repalamod_leggings_haste",
                RepalamodModItems.GREEN_PALADIUM_LEGGINGS.get());

        apply(player, EquipmentSlot.FEET, MobEffects.MOVEMENT_SPEED, 1, "repalamod_boots_speed",
                RepalamodModItems.GREEN_PALADIUM_BOOTS.get());

        grant(player, wearsSet(player,
                        RepalamodModItems.ENDIUM_HELMET.get(),
                        RepalamodModItems.ENDIUM_CHESTPLATE.get(),
                        RepalamodModItems.ENDIUM_LEGGINGS.get(),
                        RepalamodModItems.ENDIUM_BOOTS.get()),
                MobEffects.INVISIBILITY, 0, "repalamod_endium_set_invisibility");
    }

    private static boolean wearsSet(ServerPlayer player, Item head, Item chest, Item legs, Item feet) {
        return player.getItemBySlot(EquipmentSlot.HEAD).getItem() == head
                && player.getItemBySlot(EquipmentSlot.CHEST).getItem() == chest
                && player.getItemBySlot(EquipmentSlot.LEGS).getItem() == legs
                && player.getItemBySlot(EquipmentSlot.FEET).getItem() == feet;
    }

    private static void apply(ServerPlayer player, EquipmentSlot slot, MobEffect effect, int amplifier, String flag, Item... items) {
        Item worn = player.getItemBySlot(slot).getItem();
        boolean wearing = false;
        for (Item item : items) {
            if (worn == item) {
                wearing = true;
                break;
            }
        }
        grant(player, wearing, effect, amplifier, flag);
    }

    private static void grant(ServerPlayer player, boolean active, MobEffect effect, int amplifier, String flag) {
        CompoundTag data = player.getPersistentData();
        if (active) {
            player.addEffect(new MobEffectInstance(effect, DURATION, amplifier, false, false, false));
            data.putBoolean(flag, true);
        } else if (data.getBoolean(flag)) {
            removeOwnEffect(player, effect, amplifier);
            data.putBoolean(flag, false);
        }
    }

    /** Removes the armour's effect only, and gives back the potion or beacon effect it was covering. */
    private static void removeOwnEffect(ServerPlayer player, MobEffect effect, int amplifier) {
        MobEffectInstance current = player.getEffect(effect);
        if (current == null || current.isVisible() || current.getAmplifier() != amplifier
                || current.getDuration() > DURATION) return;
        CompoundTag saved = current.save(new CompoundTag());
        player.removeEffect(effect);
        if (saved.contains("HiddenEffect")) {
            MobEffectInstance covered = MobEffectInstance.load(saved.getCompound("HiddenEffect"));
            if (covered != null) player.addEffect(covered);
        }
    }
}