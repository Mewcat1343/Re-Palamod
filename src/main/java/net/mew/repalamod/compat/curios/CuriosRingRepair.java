package net.mew.repalamod.compat.curios;

import net.mew.repalamod.content.ring.RingRepair;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.function.Consumer;

/** The three places for rings, given to the players by data/repalamod/curios. */
public final class CuriosRingRepair {
    private static final String SLOT = "ring";

    private static void rings(ServerPlayer player, Consumer<IDynamicStackHandler> action) {
        CuriosApi.getCuriosInventory(player).ifPresent(handler -> handler.getStacksHandler(SLOT).ifPresent(slots -> action.accept(slots.getStacks())));
    }

    @SubscribeEvent
    public void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % RingRepair.INTERVAL != 0) return;
        rings(player, stacks -> {
            for (int i = 0; i < stacks.getSlots(); i++) {
                ItemStack ring = stacks.getStackInSlot(i);
                if (RingRepair.mend(player, ring)) stacks.setStackInSlot(i, ring);
            }
        });
    }

    @SubscribeEvent
    public void onXp(PlayerXpEvent.PickupXp event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        rings(player, stacks -> {
            int budget = event.getOrb().getValue() * 2;
            for (int i = 0; i < stacks.getSlots() && budget > 0; i++) budget = RingRepair.feed(stacks.getStackInSlot(i), budget);
        });
    }
}
