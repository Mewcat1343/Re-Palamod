package net.mew.repalamod.content.cave;

import net.mew.repalamod.content.machine.MachineMenu;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;

import javax.annotation.Nullable;

public class GeodeCrackerMenu extends MachineMenu {
    public static final int WIDTH = 226, HEIGHT = 244, SLOT_X = 105, SLOT_Y = 70;
    @Nullable
    private final GeodeCrackerEntity cracker;

    public static GeodeCrackerMenu fromNetwork(int id, Inventory inventory, FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        return new GeodeCrackerMenu(id, inventory, clientItems(inventory, pos, 1), new SimpleContainerData(1), pos, null);
    }

    GeodeCrackerMenu(int id, Inventory inventory, GeodeCrackerEntity cracker) {
        this(id, inventory, cracker.items, cracker.data(), cracker.getBlockPos(), cracker);
    }

    private GeodeCrackerMenu(int id, Inventory inventory, IItemHandler items, ContainerData data, BlockPos pos, @Nullable GeodeCrackerEntity cracker) {
        super(MachineRegistry.GEODE_CRACKER_MENU.get(), id, items, data, pos);
        this.cracker = cracker;
        input(new SlotItemHandler(items, 0, SLOT_X, SLOT_Y) {
            // the window draws the geode itself while it breaks
            @Override
            public boolean isActive() {
                return progress() < 0;
            }
        });
        inventory(inventory, 33, 152, 210);
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        return button == 0 && cracker != null && cracker.press();
    }

    /** From 0 to 1 while the vise closes, -1 at rest. */
    public float progress() {
        return data.get(0) < 0 ? -1 : data.get(0) / (float) GeodeCrackerEntity.TIME;
    }

    public ItemStack geode() {
        return slots.get(0).getItem();
    }

    public boolean ready() {
        return progress() < 0 && GeodeMachineEntity.raw(geode());
    }
}
