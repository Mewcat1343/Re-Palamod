package net.mew.repalamod.content.backpack;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

public class BackpackItem extends Item {
    private final int storageSlots;
    private final int ringLines;
    private final int color;

    public BackpackItem(Properties properties, int storageSlots, int ringLines, int color) {
        super(properties.stacksTo(1));
        this.storageSlots = storageSlots;
        this.ringLines = ringLines;
        this.color = color;
    }

    public int storageSlots() { return storageSlots; }
    public int ringLines() { return ringLines; }
    public int ringSlots() { return ringLines * BackpackLayout.RING_SLOTS_PER_LINE; }
    public int color() { return color; }

    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer sp)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        int slot = hand == InteractionHand.MAIN_HAND ? sp.getInventory().selected : 40;
        BackpackLayout layout = new BackpackLayout(storageSlots, ringLines);
        BackpackContainer container = new BackpackContainer(sp, stack, layout.storage + layout.ringCount);
        NetworkHooks.openScreen(sp,
                new SimpleMenuProvider((id, inv, p) -> new BackpackMenus(id, inv, container, stack, slot, layout, color),
                        stack.getHoverName()),
                buf -> {
                    buf.writeVarInt(storageSlots);
                    buf.writeVarInt(ringLines);
                    buf.writeInt(color);
                    buf.writeVarInt(slot);
                });
        return InteractionResultHolder.sidedSuccess(stack, false);
    }
}
