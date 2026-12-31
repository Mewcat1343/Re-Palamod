package net.mew.repalamod.content.anvil;

import net.mew.repalamod.content.machine.MachineRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * An anvil that never wears out and forgets a part of the former repairs, which make each one dearer than the last.
 * It stays out of the vanilla tag of anvils: the game damages the blocks of that tag.
 */
public class MetalAnvilBlock extends AnvilBlock {
    /** Share of the former repairs that is still paid, in percent. */
    private final int kept;

    public MetalAnvilBlock(Properties properties, int kept) {
        super(properties);
        this.kept = kept;
    }

    @Nullable
    @Override
    public MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        return new SimpleMenuProvider((id, inventory, player) -> new Menu(id, inventory, ContainerLevelAccess.create(level, pos), kept), getName());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.repalamod.metal_anvil", 100 - kept).withStyle(ChatFormatting.GRAY));
    }

    /** The vanilla menu, whose screen only has to be told the price. */
    public static class Menu extends AnvilMenu {
        private final int kept;
        private boolean pricing;

        /** On the client: the server knows the share and sends the price. */
        public Menu(int id, Inventory inventory) {
            this(id, inventory, ContainerLevelAccess.NULL, -1);
        }

        Menu(int id, Inventory inventory, ContainerLevelAccess access, int kept) {
            super(id, inventory, access);
            this.kept = kept;
        }

        @Override
        public MenuType<?> getType() {
            return MachineRegistry.METAL_ANVIL_MENU.get();
        }

        @Override
        protected boolean isValidBlock(BlockState state) {
            return state.getBlock() instanceof MetalAnvilBlock;
        }

        @Override
        public void createResult() {
            if (kept < 0) return;
            ItemStack first = inputSlots.getItem(0), second = inputSlots.getItem(1);
            int firstCost = first.getBaseRepairCost(), secondCost = second.getBaseRepairCost();
            pricing = true;
            try {
                if (firstCost > 0) first.setRepairCost(firstCost * kept / 100);
                if (secondCost > 0) second.setRepairCost(secondCost * kept / 100);
                super.createResult();
            } finally {
                if (firstCost > 0) first.setRepairCost(firstCost);
                if (secondCost > 0) second.setRepairCost(secondCost);
                pricing = false;
            }
            broadcastChanges();
        }

        /** Not while the costs written on the items are changed. */
        @Override
        public void broadcastChanges() {
            if (!pricing) super.broadcastChanges();
        }
    }
}
