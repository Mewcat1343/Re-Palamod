package net.mew.repalamod.grinder;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

public class GrinderMenu extends AbstractContainerMenu {
    private static final int MACHINE = GrinderBlockEntity.SLOTS;
    private final ContainerData data;
    private final BlockPos pos;

    public static GrinderMenu fromNetwork(int id, Inventory inv, FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        ItemStackHandler handler = inv.player.level().getBlockEntity(pos) instanceof GrinderBlockEntity be
                ? be.items : new ItemStackHandler(MACHINE);
        return new GrinderMenu(id, inv, handler, new SimpleContainerData(7), pos);
    }

    public GrinderMenu(int id, Inventory inv, ItemStackHandler handler, ContainerData data, BlockPos pos) {
        super(GrinderRegistry.GRINDER_MENU.get(), id);
        this.data = data;
        this.pos = pos;

        addSlot(new SlotItemHandler(handler, GrinderBlockEntity.INPUT, GrinderLayout.MELT_X + 1, GrinderLayout.MELT_Y + 1));
        addSlot(new SlotItemHandler(handler, GrinderBlockEntity.PATTERN, GrinderLayout.PATTERN_X + 1, GrinderLayout.PATTERN_Y + 1));
        addSlot(new SlotItemHandler(handler, GrinderBlockEntity.SOCKET, GrinderLayout.SOCKET_X + 1, GrinderLayout.SOCKET_Y + 1));
        addSlot(new SlotItemHandler(handler, GrinderBlockEntity.OUTPUT, GrinderLayout.OUT_X + 1, GrinderLayout.OUT_Y + 1) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        addSlot(new SlotItemHandler(handler, GrinderBlockEntity.TOOL, GrinderLayout.UP_TOOL_X + 1, GrinderLayout.UP_Y + 1));
        addSlot(new SlotItemHandler(handler, GrinderBlockEntity.MODIFIER, GrinderLayout.UP_MOD_X + 1, GrinderLayout.UP_Y + 1));
        addSlot(new SlotItemHandler(handler, GrinderBlockEntity.UPGRADE_OUT, GrinderLayout.UP_OUT_X + 1, GrinderLayout.UP_Y + 1) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                addSlot(new Slot(inv, c + r * 9 + 9, GrinderLayout.INV_X + 1 + c * 18, GrinderLayout.INV_Y + 1 + r * 18));
            }
        }
        for (int c = 0; c < 9; c++) {
            addSlot(new Slot(inv, c, GrinderLayout.INV_X + 1 + c * 18, GrinderLayout.HOTBAR_Y + 1));
        }
        addDataSlots(data);
    }

    public int tank() { return data.get(0); }
    public int tankType() { return data.get(1); }
    public int meltProgress() { return data.get(2); }
    public int craftProgress() { return data.get(3); }
    public boolean formed() { return data.get(4) != 0; }
    public int craftTotal() { return Math.max(1, data.get(5)); }
    public int upgradeProgress() { return data.get(6); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < MACHINE) {
            if (!moveItemStackTo(stack, MACHINE, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, MACHINE, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.distanceToSqr(Vec3.atCenterOf(pos)) <= 64.0D;
    }
}