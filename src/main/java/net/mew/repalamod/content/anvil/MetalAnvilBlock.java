package net.mew.repalamod.content.anvil;

import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.content.amulet.AmuletFusion;
import net.mew.repalamod.content.Details;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * An anvil that forgets a part of the former repairs, which make each one dearer than the last.
 * The one of paladium never breaks; the two others do, now and then. They stay out of the vanilla tag of anvils, whose blocks wear out faster.
 */
public class MetalAnvilBlock extends AnvilBlock {
    /** Share of the former repairs that is still paid, in percent. */
    private final int kept;
    /** One chance in that many to break at each use, 0 for never. */
    private final int uses;

    public MetalAnvilBlock(Properties properties, int kept, int uses) {
        super(properties);
        this.kept = kept;
        this.uses = uses;
    }

    @Nullable
    @Override
    public MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        return new SimpleMenuProvider((id, inventory, player) -> new Menu(id, inventory, ContainerLevelAccess.create(level, pos), kept), getName());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Details.line("tooltip.repalamod.metal_anvil", 100 - kept));
        tooltip.add(uses == 0 ? Details.line("tooltip.repalamod.metal_anvil.unbreakable") : Details.line("tooltip.repalamod.metal_anvil.uses", uses));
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
        protected void onTake(Player player, ItemStack stack) {
            super.onTake(player, stack);
            access.execute((level, pos) -> {
                if (player.getAbilities().instabuild || !(level.getBlockState(pos).getBlock() instanceof MetalAnvilBlock anvil) || anvil.uses == 0 || player.getRandom().nextInt(anvil.uses) > 0) return;
                level.removeBlock(pos, false);
                level.levelEvent(LevelEvent.SOUND_ANVIL_BROKEN, pos, 0);
            });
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
            ItemStack merged = access.evaluate((level, pos) -> level.getBlockState(pos).is(ModBlocks.PALADIUM_ANVIL.get()), false) ? AmuletFusion.merge(first, second) : ItemStack.EMPTY;
            if (!merged.isEmpty()) {
                resultSlots.setItem(0, merged);
                setMaximumCost(AmuletFusion.COST);
                repairItemCountCost = 1;
                broadcastChanges();
                return;
            }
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
