package net.mew.repalamod.content.armor;

import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModItems;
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
                ModItems.PALADIUM_HELMET.get(), ModItems.ORDER_HELMET.get(), ModItems.CHAOS_HELMET.get(),
                ModItems.GREEN_PALADIUM_HELMET.get());

        apply(player, EquipmentSlot.LEGS, MobEffects.DIG_SPEED, 1, "repalamod_leggings_haste",
                ModItems.GREEN_PALADIUM_LEGGINGS.get());

        apply(player, EquipmentSlot.FEET, MobEffects.MOVEMENT_SPEED, 1, "repalamod_boots_speed",
                ModItems.GREEN_PALADIUM_BOOTS.get());

        grant(player, LegendaryArmors.wears(player, EquipmentSlot.HEAD, ModItems.SCUBA_HELMET), MobEffects.WATER_BREATHING, 0, "repalamod_scuba");
        grant(player, LegendaryArmors.wears(player, EquipmentSlot.HEAD, ModItems.CAVE_HELMET) && LegendaryArmors.inCave(player), MobEffects.NIGHT_VISION, 0, "repalamod_cave_helmet");
        grant(player, LegendaryArmors.wears(player, EquipmentSlot.CHEST, ModItems.JUMP_CHEST), MobEffects.JUMP, 1, "repalamod_jump_chest");

        grant(player, Profiles.server().is(Toggle.ENDIUM_INVISIBILITY) && wearsSet(player,
                        ModItems.ENDIUM_HELMET.get(),
                        ModItems.ENDIUM_CHESTPLATE.get(),
                        ModItems.ENDIUM_LEGGINGS.get(),
                        ModItems.ENDIUM_BOOTS.get()),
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
        boolean enabled = Profiles.server().is(Toggle.ARMOR_EFFECTS);
        for (Item item : items) {
            if (enabled && worn == item) {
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
