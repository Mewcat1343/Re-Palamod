package net.mew.repalamod.content.ring;

import net.mew.repalamod.content.backpack.BackpackContainer;
import net.mew.repalamod.content.backpack.BackpackItem;
import net.mew.repalamod.content.backpack.BackpackMenus;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = "repalamod")
public final class RingRepair {
    private static final int INTERVAL = 20;
    private static final int POINTS_PER_RING = 4;

    private RingRepair() {}

    private static ItemStack findBackpack(ServerPlayer player) {
        Inventory inv = player.getInventory();
        for (ItemStack s : inv.items) {
            if (s.getItem() instanceof BackpackItem b && b.ringSlots() > 0) return s;
        }
        ItemStack off = inv.offhand.get(0);
        return off.getItem() instanceof BackpackItem b && b.ringSlots() > 0 ? off : ItemStack.EMPTY;
    }

    private static ItemStack firstDamaged(List<ItemStack> targets) {
        for (ItemStack s : targets) {
            if (!s.isEmpty() && s.isDamaged() && !(s.getItem() instanceof RingItem)
                    && !(s.getItem() instanceof BackpackItem)) return s;
        }
        return ItemStack.EMPTY;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % INTERVAL != 0 || player.containerMenu instanceof BackpackMenus) return;
        ItemStack backpack = findBackpack(player);
        if (backpack.isEmpty() || !backpack.hasTag()) return;
        BackpackItem item = (BackpackItem) backpack.getItem();

        List<ItemStack> targets = new ArrayList<>();
        targets.add(player.getMainHandItem());
        targets.add(player.getOffhandItem());
        targets.addAll(player.getInventory().armor);

        NonNullList<ItemStack> items = BackpackContainer.read(backpack);
        boolean changed = false;
        int start = item.storageSlots();
        for (int i = start; i < start + item.ringSlots(); i++) {
            ItemStack ring = items.get(i);
            if (ring.isEmpty() || !(ring.getItem() instanceof RingItem)) continue;
            ItemStack target = firstDamaged(targets);
            if (target.isEmpty()) break;
            int amount = Math.min(POINTS_PER_RING, target.getDamageValue());
            amount = Math.min(amount, ring.getMaxDamage() - ring.getDamageValue());
            if (amount <= 0) continue;
            target.setDamageValue(target.getDamageValue() - amount);
            if (ring.hurt(amount, player.getRandom(), player)) {
                items.set(i, ItemStack.EMPTY);
                player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_BREAK,
                        SoundSource.PLAYERS, 0.8F, 1.0F);
            }
            changed = true;
        }
        if (changed) BackpackContainer.write(backpack, items);
    }

    @SubscribeEvent
    public static void onXp(PlayerXpEvent.PickupXp event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.containerMenu instanceof BackpackMenus) return;
        ItemStack backpack = findBackpack(player);
        if (backpack.isEmpty() || !backpack.hasTag()) return;
        BackpackItem item = (BackpackItem) backpack.getItem();

        NonNullList<ItemStack> items = BackpackContainer.read(backpack);
        int budget = event.getOrb().getValue() * 2;
        boolean changed = false;
        int start = item.storageSlots();
        for (int i = start; i < start + item.ringSlots() && budget > 0; i++) {
            ItemStack ring = items.get(i);
            if (ring.isEmpty() || !ring.isDamaged()
                    || EnchantmentHelper.getItemEnchantmentLevel(Enchantments.MENDING, ring) <= 0) continue;
            int fix = Math.min(budget, ring.getDamageValue());
            ring.setDamageValue(ring.getDamageValue() - fix);
            budget -= fix;
            changed = true;
        }
        if (changed) BackpackContainer.write(backpack, items);
    }
}
