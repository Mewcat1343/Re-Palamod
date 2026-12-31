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

/** The rings at work: those of a backpack here, those worn with Curios in the compat package. */
@Mod.EventBusSubscriber(modid = "repalamod")
public final class RingRepair {
    public static final int INTERVAL = 20;
    private static final int POINTS_PER_RING = 4;

    private RingRepair() {}

    /** Moves some durability from the ring to the first worn or held item of its metal. True when the ring changed; it may be empty then. */
    public static boolean mend(ServerPlayer player, ItemStack stack) {
        if (!(stack.getItem() instanceof RingItem ring)) return false;
        List<ItemStack> targets = new ArrayList<>(player.getInventory().armor);
        targets.add(player.getMainHandItem());
        targets.add(player.getOffhandItem());
        for (ItemStack target : targets) {
            if (target.isEmpty() || !ring.mends(target)) continue;
            int amount = Math.min(Math.min(POINTS_PER_RING, target.getDamageValue()), stack.getMaxDamage() - stack.getDamageValue());
            if (amount <= 0) return false;
            target.setDamageValue(target.getDamageValue() - amount);
            if (stack.hurt(amount, player.getRandom(), player)) {
                stack.shrink(1);
                player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.8F, 1.0F);
            }
            return true;
        }
        return false;
    }

    /** A ring with Mending fills itself with experience. Returns what is left of it. */
    public static int feed(ItemStack stack, int budget) {
        if (!(stack.getItem() instanceof RingItem) || !stack.isDamaged() || EnchantmentHelper.getItemEnchantmentLevel(Enchantments.MENDING, stack) <= 0) return budget;
        int fix = Math.min(budget, stack.getDamageValue());
        stack.setDamageValue(stack.getDamageValue() - fix);
        return budget - fix;
    }

    private static ItemStack findBackpack(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        for (ItemStack stack : inventory.items) if (stack.getItem() instanceof BackpackItem item && item.ringSlots() > 0) return stack;
        ItemStack off = inventory.offhand.get(0);
        return off.getItem() instanceof BackpackItem item && item.ringSlots() > 0 ? off : ItemStack.EMPTY;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % INTERVAL != 0 || player.containerMenu instanceof BackpackMenus) return;
        ItemStack backpack = findBackpack(player);
        if (backpack.isEmpty() || !backpack.hasTag()) return;
        BackpackItem item = (BackpackItem) backpack.getItem();
        NonNullList<ItemStack> items = BackpackContainer.read(backpack);
        boolean changed = false;
        for (int i = item.storageSlots(); i < item.storageSlots() + item.ringSlots(); i++) changed |= mend(player, items.get(i));
        if (changed) BackpackContainer.write(backpack, items);
    }

    @SubscribeEvent
    public static void onXp(PlayerXpEvent.PickupXp event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.containerMenu instanceof BackpackMenus) return;
        ItemStack backpack = findBackpack(player);
        if (backpack.isEmpty() || !backpack.hasTag()) return;
        BackpackItem item = (BackpackItem) backpack.getItem();
        NonNullList<ItemStack> items = BackpackContainer.read(backpack);
        int all = event.getOrb().getValue() * 2, budget = all;
        for (int i = item.storageSlots(); i < item.storageSlots() + item.ringSlots() && budget > 0; i++) budget = feed(items.get(i), budget);
        if (budget < all) BackpackContainer.write(backpack, items);
    }
}
