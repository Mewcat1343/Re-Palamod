package net.mew.repalamod.content.grinder;

import net.mew.repalamod.content.machine.MachineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import org.jetbrains.annotations.Nullable;

public class GrinderMenu extends MachineMenu {
    private static final int MELT_SLOT = 4;

    public static GrinderMenu fromNetwork(int id, Inventory inventory, FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        IItemHandler items = inventory.player.level().getBlockEntity(pos) instanceof GrinderBlockEntity grinder ? grinder.items : new ItemStackHandler(GrinderBlockEntity.SLOTS);
        return new GrinderMenu(id, inventory, items, new SimpleContainerData(7), pos);
    }

    public GrinderMenu(int id, Inventory inventory, IItemHandler items, ContainerData data, BlockPos pos) {
        super(GrinderRegistry.GRINDER_MENU.get(), id, items, data, pos);
        input(GrinderBlockEntity.PATTERN, GrinderLayout.IN_X, GrinderLayout.PATTERN_Y);
        input(GrinderBlockEntity.SOCKET, GrinderLayout.IN_X, GrinderLayout.SOCKET_Y);
        input(GrinderBlockEntity.TOOL, GrinderLayout.IN_X, GrinderLayout.UPGRADE_Y);
        input(GrinderBlockEntity.MODIFIER, GrinderLayout.MODIFIER_X, GrinderLayout.UPGRADE_Y);
        input(GrinderBlockEntity.INPUT, GrinderLayout.MELT_X, GrinderLayout.MELT_Y);
        output(GrinderBlockEntity.OUTPUT, GrinderLayout.OUT_X, GrinderLayout.OUT_Y);
        output(GrinderBlockEntity.UPGRADE_OUT, GrinderLayout.OUT_X, GrinderLayout.UPGRADE_Y);
        inventory(inventory, GrinderLayout.INVENTORY_X, GrinderLayout.INVENTORY_Y, GrinderLayout.HOTBAR_Y);
    }

    /** Gear is only melted when it is put there by hand: a shift-click must never destroy it. */
    @Override
    protected boolean moveItemStackTo(ItemStack stack, int start, int end, boolean reverse) {
        return super.moveItemStackTo(stack, start, start == 0 && stack.isDamageableItem() ? MELT_SLOT : end, reverse);
    }

    public int tank() { return data.get(0); }
    public int tankType() { return data.get(1); }
    public int meltProgress() { return data.get(2); }
    public int craftProgress() { return data.get(3); }
    public boolean formed() { return data.get(4) != 0; }
    public int craftTotal() { return Math.max(1, data.get(5)); }
    public int upgradeProgress() { return data.get(6); }

    @Override
    protected boolean belongsTo(@Nullable BlockEntity entity) {
        return entity instanceof GrinderBlockEntity grinder && grinder.items == items;
    }
}
