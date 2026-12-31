package net.mew.repalamod.content.gadget;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModItems;
import net.mew.repalamod.registry.ModTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Voidstones destroy common blocks as they are picked up. The mining one gives a little experience for them. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Voidstones {
    private static final int BLOCKS_PER_XP = 16;

    private Voidstones() {}

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onPickup(EntityItemPickupEvent event) {
        ItemEntity item = event.getItem();
        ItemStack stack = item.getItem();
        Player player = event.getEntity();
        if (!stack.is(ModTags.VOIDED) || stack.hasTag() || item.hasPickUpDelay() || !Profiles.server().is(Toggle.GADGETS)) return;
        boolean simple = false, mining = false;
        for (ItemStack carried : player.getInventory().items) {
            if (!SwitchableItem.isOn(carried)) continue;
            simple |= carried.is(ModItems.VOIDSTONE.get());
            mining |= carried.is(ModItems.MINAGE_VOIDSTONE.get());
        }
        if (!simple && !mining) return;
        int count = stack.getCount();
        event.setCanceled(true);
        item.discard();
        if (mining) {
            int xp = count / BLOCKS_PER_XP + (player.getRandom().nextInt(BLOCKS_PER_XP) < count % BLOCKS_PER_XP ? 1 : 0);
            if (xp > 0) player.giveExperiencePoints(xp);
        }
    }
}
