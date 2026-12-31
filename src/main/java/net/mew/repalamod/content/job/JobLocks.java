package net.mew.repalamod.content.job;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

/** An item of the {@link JobTable} cannot be crafted, used, worn nor placed before its level. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class JobLocks {
    private JobLocks() {}

    public static boolean on() {
        return Profiles.current().is(Toggle.JOBS) && Profiles.current().is(Toggle.JOB_LOCKS);
    }

    /** What the player still lacks for this item, or null. */
    @Nullable
    public static JobTable.Lock missing(Player player, ItemStack stack) {
        JobTable.Lock lock = stack.isEmpty() ? null : JobTable.lock(stack.getItem());
        return lock == null || lock.step() <= 1 || !on() || Job.step(Jobs.level(player, lock.job())) >= lock.step() ? null : lock;
    }

    /** Machines that play a player are never held back. */
    private static boolean blocks(Player player, ItemStack stack) {
        if (player.isCreative() || player.isSpectator() || player instanceof FakePlayer) return false;
        JobTable.Lock lock = missing(player, stack);
        if (lock == null) return false;
        if (player instanceof ServerPlayer) player.displayClientMessage(text(lock).withStyle(ChatFormatting.RED), true);
        return true;
    }

    /** "Miner level 8 required" */
    public static MutableComponent text(JobTable.Lock lock) {
        return Component.translatable("jobs.repalamod.required", Component.translatable("job.repalamod." + lock.job().id()), lock.level());
    }

    // --- Crafting ----------------------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onOpen(PlayerContainerEvent.Open event) {
        guard(event.getContainer());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        guard(event.getEntity().inventoryMenu);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        guard(event.getEntity().inventoryMenu);
    }

    /** Every slot nothing can be put in is a result: crafting tables, furnaces, anvils and the machines alike. */
    public static void guard(AbstractContainerMenu menu) {
        ItemStack anything = new ItemStack(Items.STICK);
        for (int i = 0; i < menu.slots.size(); i++) {
            Slot slot = menu.slots.get(i);
            if (slot instanceof ResultGuard || slot.container instanceof Inventory || slot.mayPlace(anything)) continue;
            menu.slots.set(i, new ResultGuard(slot));
        }
    }

    /** The slot it hides, except that a locked result cannot be taken. */
    public static final class ResultGuard extends Slot {
        private final Slot slot;

        private ResultGuard(Slot slot) {
            super(slot.container, slot.getContainerSlot(), slot.x, slot.y);
            this.slot = slot;
            index = slot.index;
        }

        @Override
        public boolean mayPickup(Player player) {
            // what can be put back was not made here
            return slot.mayPickup(player) && (slot.mayPlace(getItem()) || !blocks(player, getItem()));
        }

        @Override
        public void onQuickCraft(ItemStack left, ItemStack taken) {
            slot.onQuickCraft(left, taken);
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            slot.onTake(player, stack);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return slot.mayPlace(stack);
        }

        @Override
        public ItemStack getItem() {
            return slot.getItem();
        }

        @Override
        public boolean hasItem() {
            return slot.hasItem();
        }

        @Override
        public void setByPlayer(ItemStack stack) {
            slot.setByPlayer(stack);
        }

        @Override
        public void set(ItemStack stack) {
            slot.set(stack);
        }

        @Override
        public void setChanged() {
            slot.setChanged();
        }

        @Override
        public int getMaxStackSize() {
            return slot.getMaxStackSize();
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return slot.getMaxStackSize(stack);
        }

        @Override
        public ItemStack remove(int amount) {
            return slot.remove(amount);
        }

        @Override
        public boolean isActive() {
            return slot.isActive();
        }

        @Override
        public boolean allowModification(Player player) {
            return mayPickup(player) && slot.allowModification(player);
        }
    }

    // --- Using, wearing and placing ----------------------------------------------------------------------------------

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (!blocks(event.getEntity(), event.getItemStack())) return;
        event.setCancellationResult(InteractionResult.FAIL);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUseOn(PlayerInteractEvent.RightClickBlock event) {
        if (blocks(event.getEntity(), event.getItemStack())) event.setUseItem(Event.Result.DENY);
        var block = event.getLevel().getBlockState(event.getPos()).getBlock();
        // the chests found in the world stay open to everybody
        if (!(block instanceof ChestBlock) && blocks(event.getEntity(), new ItemStack(block))) event.setUseBlock(Event.Result.DENY);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUseOnEntity(PlayerInteractEvent.EntityInteract event) {
        if (!blocks(event.getEntity(), event.getItemStack())) return;
        event.setCancellationResult(InteractionResult.FAIL);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onDig(PlayerEvent.BreakSpeed event) {
        if (blocks(event.getEntity(), event.getEntity().getMainHandItem())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (blocks(event.getEntity(), event.getEntity().getMainHandItem())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onWear(LivingEquipmentChangeEvent event) {
        EquipmentSlot slot = event.getSlot();
        if (!slot.isArmor() || !(event.getEntity() instanceof ServerPlayer player) || !blocks(player, event.getTo())) return;
        // the slot is being read: it empties right after
        RepalamodMod.queueServerWork(1, () -> {
            ItemStack worn = player.getItemBySlot(slot);
            if (!player.isAlive() || !blocks(player, worn)) return;
            player.setItemSlot(slot, ItemStack.EMPTY);
            if (!player.getInventory().add(worn)) player.drop(worn, false);
        });
    }
}
