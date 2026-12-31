package net.mew.repalamod.content.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/** Seven slots, one for each block of the bridge, from the nearest to the farthest. */
public class DrawbridgeMenu extends MachineMenu {
    public static final int WIDTH = 212, HEIGHT = 226, SLOTS_X = 36, SLOTS_Y = 46, STEP = 20;
    @Nullable
    private final DrawbridgeBlockEntity bridge;

    public static DrawbridgeMenu fromNetwork(int id, Inventory inventory, FriendlyByteBuf buffer) {
        return new DrawbridgeMenu(id, inventory, new ItemStackHandler(DrawbridgeBlockEntity.LENGTH), new SimpleContainerData(DrawbridgeBlockEntity.DATA), buffer.readBlockPos(), null);
    }

    DrawbridgeMenu(int id, Inventory inventory, DrawbridgeBlockEntity bridge) {
        this(id, inventory, bridge.items, bridge.data(), bridge.getBlockPos(), bridge);
    }

    private DrawbridgeMenu(int id, Inventory inventory, IItemHandler items, ContainerData data, BlockPos pos, @Nullable DrawbridgeBlockEntity bridge) {
        super(MachineRegistry.DRAWBRIDGE_MENU.get(), id, items, data, pos);
        this.bridge = bridge;
        for (int i = 0; i < DrawbridgeBlockEntity.LENGTH; i++) input(i, SLOTS_X + 2 + i * STEP, SLOTS_Y);
        inventory(inventory, 26, 136, 194);
    }

    /** The screen sends the direction that was clicked. */
    @Override
    public boolean clickMenuButton(Player player, int way) {
        return bridge != null && way >= 0 && way < 6 && bridge.turn(Direction.from3DDataValue(way));
    }

    public int extended() {
        return data.get(0);
    }

    public Direction facing() {
        return Direction.from3DDataValue(data.get(1));
    }

    @Override
    protected boolean belongsTo(@Nullable BlockEntity entity) {
        return entity instanceof DrawbridgeBlockEntity other && (bridge == null || other == bridge);
    }
}
