package net.mew.repalamod.content.furnace;


import net.mew.repalamod.registry.ModItems;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.ForgeHooks;

public class PalafurnaceMenu extends AbstractContainerMenu {

    private final Container container;
    private final ContainerData data;

    public static PalafurnaceMenu fromNetwork(int id, Inventory inventory, FriendlyByteBuf buffer) {
        return new PalafurnaceMenu(id, inventory, new SimpleContainer(4), new SimpleContainerData(5));
    }

    public PalafurnaceMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(PalafurnaceRegistry.PALAFURNACE_MENU.get(), id);
        checkContainerSize(container, 4);
        checkContainerDataCount(data, 5);
        this.container = container;
        this.data = data;

        this.addSlot(new Slot(container, PalafurnaceBlockEntity.SLOT_INPUT, PalafurnaceLayout.INPUT_X, PalafurnaceLayout.TOP_Y));
        this.addSlot(new Slot(container, PalafurnaceBlockEntity.SLOT_FUEL, PalafurnaceLayout.INPUT_X, PalafurnaceLayout.FUEL_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ForgeHooks.getBurnTime(stack, RecipeType.SMELTING) > 0 || stack.is(Items.BUCKET);
            }

            @Override
            public int getMaxStackSize(ItemStack stack) {
                return stack.is(Items.BUCKET) ? 1 : super.getMaxStackSize(stack);
            }
        });
        this.addSlot(new ResultSlot(container, PalafurnaceBlockEntity.SLOT_OUTPUT, PalafurnaceLayout.OUT_X, PalafurnaceLayout.OUT_Y));
        this.addSlot(new Slot(container, PalafurnaceBlockEntity.SLOT_UPGRADE, PalafurnaceLayout.UPGRADE_X, PalafurnaceLayout.TOP_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModItems.FURNACE_UPGRADE.get());
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, PalafurnaceLayout.INVENTORY_X + col * 18, PalafurnaceLayout.INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, PalafurnaceLayout.INVENTORY_X + col * 18, PalafurnaceLayout.HOTBAR_Y));
        }

        this.addDataSlots(data);
    }

    public float litFraction() {
        int duration = data.get(1);
        if (duration == 0) {
            duration = 200;
        }
        return Mth.clamp(data.get(0) / (float) duration, 0.0F, 1.0F);
    }

    public float progressFraction() {
        int progress = data.get(2);
        int total = data.get(3);
        return total != 0 && progress != 0 ? Mth.clamp(progress / (float) total, 0.0F, 1.0F) : 0.0F;
    }

    public double speed() {
        return data.get(4) / 100.0D;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();
            if (index == PalafurnaceBlockEntity.SLOT_OUTPUT) {
                if (!this.moveItemStackTo(stack, 4, 40, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(stack, copy);
            } else if (index > PalafurnaceBlockEntity.SLOT_UPGRADE) {
                if (stack.is(ModItems.FURNACE_UPGRADE.get())) {
                    if (!this.moveItemStackTo(stack, 3, 4, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (canSmelt(player, stack)) {
                    if (!this.moveItemStackTo(stack, 0, 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (ForgeHooks.getBurnTime(stack, RecipeType.SMELTING) > 0) {
                    if (!this.moveItemStackTo(stack, 1, 2, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (index < 31) {
                    if (!this.moveItemStackTo(stack, 31, 40, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (!this.moveItemStackTo(stack, 4, 31, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack, 4, 40, false)) {
                return ItemStack.EMPTY;
            }

            if (stack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            if (stack.getCount() == copy.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, stack);
        }
        return copy;
    }

    private boolean canSmelt(Player player, ItemStack stack) {
        return player.level().getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SimpleContainer(stack), player.level())
                .isPresent();
    }

    private static class ResultSlot extends Slot {

        ResultSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            if (this.container instanceof PalafurnaceBlockEntity furnace) {
                furnace.awardStoredExperience(player);
            }
            super.onTake(player, stack);
        }
    }
}
