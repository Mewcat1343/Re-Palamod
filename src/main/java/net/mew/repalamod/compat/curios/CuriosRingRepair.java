package net.mew.repalamod.compat.curios;

import net.mew.repalamod.content.ring.RingItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.ArrayList;
import java.util.List;

public final class CuriosRingRepair {
    private static final String SLOT = "ring";
    private static final int INTERVAL = 20;
    private static final int POINTS_PER_RING = 4;

    private static ItemStack firstDamaged(Player player) {
        List<ItemStack> targets = new ArrayList<>();
        targets.add(player.getMainHandItem());
        targets.add(player.getOffhandItem());
        targets.addAll(player.getInventory().armor);
        for (ItemStack stack : targets) {
            if (!stack.isEmpty() && stack.isDamaged() && !(stack.getItem() instanceof RingItem)) return stack;
        }
        return ItemStack.EMPTY;
    }

    @SubscribeEvent
    public void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % INTERVAL != 0) return;

        CuriosApi.getCuriosInventory(player).ifPresent(handler ->
                handler.getStacksHandler(SLOT).ifPresent(slots -> {
                    IDynamicStackHandler stacks = slots.getStacks();
                    for (int i = 0; i < stacks.getSlots(); i++) {
                        ItemStack ring = stacks.getStackInSlot(i);
                        if (!(ring.getItem() instanceof RingItem)) continue;
                        ItemStack target = firstDamaged(player);
                        if (target.isEmpty()) return;

                        int amount = Math.min(POINTS_PER_RING, target.getDamageValue());
                        amount = Math.min(amount, ring.getMaxDamage() - ring.getDamageValue());
                        if (amount <= 0) continue;

                        target.setDamageValue(target.getDamageValue() - amount);
                        if (ring.hurt(amount, player.getRandom(), player)) {
                            stacks.setStackInSlot(i, ItemStack.EMPTY);
                            player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_BREAK,
                                    SoundSource.PLAYERS, 0.8F, 0.8F + player.getRandom().nextFloat() * 0.4F);
                        } else {
                            stacks.setStackInSlot(i, ring);
                        }
                    }
                }));
    }

    @SubscribeEvent
    public void onXp(PlayerXpEvent.PickupXp event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        int[] budget = { event.getOrb().getValue() * 2 };
        CuriosApi.getCuriosInventory(player).ifPresent(handler ->
                handler.getStacksHandler(SLOT).ifPresent(slots -> {
                    IDynamicStackHandler stacks = slots.getStacks();
                    for (int i = 0; i < stacks.getSlots() && budget[0] > 0; i++) {
                        ItemStack ring = stacks.getStackInSlot(i);
                        if (!(ring.getItem() instanceof RingItem) || !ring.isDamaged()
                                || EnchantmentHelper.getItemEnchantmentLevel(Enchantments.MENDING, ring) <= 0) continue;
                        int fix = Math.min(budget[0], ring.getDamageValue());
                        ring.setDamageValue(ring.getDamageValue() - fix);
                        budget[0] -= fix;
                        stacks.setStackInSlot(i, ring);
                    }
                }));
    }
}
