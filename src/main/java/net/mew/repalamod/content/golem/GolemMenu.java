package net.mew.repalamod.content.golem;

import net.mew.repalamod.content.machine.MachineRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/** The golem and what it wears, or its bags. */
public class GolemMenu extends AbstractContainerMenu {
    public static final int WIDTH = 422, HEIGHT = 227, STORAGE_WIDTH = 356, STORAGE_HEIGHT = 257;
    private static final int[][] GEAR = {{224, 106}, {171, 106}, {71, 201}, {104, 201}, {137, 201}};
    @Nullable
    public final GolemEntity golem;
    public final boolean storage;
    private final int own;

    public static GolemMenu fromNetwork(int id, Inventory inventory, FriendlyByteBuf buffer) {
        return new GolemMenu(id, inventory, inventory.player.level().getEntity(buffer.readVarInt()) instanceof GolemEntity golem ? golem : null, buffer.readBoolean());
    }

    GolemMenu(int id, Inventory inventory, @Nullable GolemEntity golem, boolean storage) {
        super(MachineRegistry.GOLEM_MENU.get(), id);
        this.golem = golem;
        this.storage = storage;
        boolean client = inventory.player.level().isClientSide || golem == null;
        if (storage) {
            Container bags = client ? new SimpleContainer(16) : golem.storage;
            for (int i = 0; i < 16; i++) addSlot(new Slot(bags, i, 142 + i % 4 * 19, 68 + i / 4 * 19));
        } else {
            Container gear = client ? new SimpleContainer(GolemSheet.GEAR) : gear(golem);
            for (int i = 0; i < GolemSheet.GEAR; i++) {
                int place = i;
                addSlot(new Slot(gear, i, GEAR[i][0], GEAR[i][1]) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return fits(place, stack);
                    }

                    @Override
                    public int getMaxStackSize() {
                        return 1;
                    }
                });
            }
        }
        own = slots.size();
        int x = storage ? 98 : 171, y = storage ? 158 : 127, step = storage ? 19 : 18;
        for (int row = 0; row < 3; row++) for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, 9 + row * 9 + column, x + column * step, y + row * step));
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, x + column * step, storage ? 218 : 185));
    }

    private static boolean fits(int place, ItemStack stack) {
        return switch (place) {
            case GolemSheet.WHITELIST -> stack.getItem() instanceof GolemItems.Whitelist;
            case GolemSheet.NAME -> stack.getItem() instanceof GolemItems.Renamer;
            default -> stack.getItem() instanceof GolemItems.Cosmetic cosmetic && cosmetic.slot == place;
        };
    }

    /** The places of the golem itself, so that two open windows never show two different things. */
    private static Container gear(GolemEntity golem) {
        return new SimpleContainer(GolemSheet.GEAR) {
            @Override
            public ItemStack getItem(int slot) {
                return golem.sheet().gear.get(slot);
            }

            @Override
            public ItemStack removeItem(int slot, int count) {
                ItemStack taken = ContainerHelper.removeItem(golem.sheet().gear, slot, count);
                if (!taken.isEmpty()) setChanged();
                return taken;
            }

            @Override
            public ItemStack removeItemNoUpdate(int slot) {
                return ContainerHelper.takeItem(golem.sheet().gear, slot);
            }

            @Override
            public void setItem(int slot, ItemStack stack) {
                golem.sheet().gear.set(slot, stack);
                setChanged();
            }

            @Override
            public void setChanged() {
                golem.changed();
            }
        };
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), before = stack.copy();
        if (!(index < own ? moveItemStackTo(stack, own, slots.size(), true) : moveItemStackTo(stack, 0, own, false))) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return golem != null && golem.isAlive() && golem.distanceToSqr(player) <= 100 && (!storage || golem.sheet().has(GolemSkill.STORAGE));
    }
}
