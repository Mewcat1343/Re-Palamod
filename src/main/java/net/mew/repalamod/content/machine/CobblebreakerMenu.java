package net.mew.repalamod.content.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraftforge.items.IItemHandler;

public class CobblebreakerMenu extends MachineMenu {
    public static final int WIDTH = 249, HEIGHT = 236, INPUT_X = 116, INPUT_Y = 50, OUTPUT_X = 72, OUTPUT_Y = 113;

    public static CobblebreakerMenu fromNetwork(int id, Inventory inventory, FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        return new CobblebreakerMenu(id, inventory, clientItems(inventory, pos, CobblebreakerBlockEntity.SLOTS), new SimpleContainerData(1), pos);
    }

    CobblebreakerMenu(int id, Inventory inventory, IItemHandler items, ContainerData data, BlockPos pos) {
        super(MachineRegistry.COBBLEBREAKER_MENU.get(), id, items, data, pos);
        input(CobblebreakerBlockEntity.INPUT, INPUT_X, INPUT_Y);
        input(CobblebreakerBlockEntity.UPGRADE, INPUT_X + 63, INPUT_Y);
        for (int i = 0; i < CobblebreakerBlockEntity.PARTICLES.size(); i++) output(CobblebreakerBlockEntity.FIRST_OUTPUT + i, OUTPUT_X + i * 18, OUTPUT_Y);
        inventory(inventory, 45, 143, 204);
    }

    public float progress() {
        return data.get(0) / 100.0F;
    }
}
