package net.mew.repalamod.content.machine;

import org.jetbrains.annotations.Nullable;
import java.util.List;
import net.mew.repalamod.content.block.SeeThroughBlock;
import net.mew.repalamod.content.treasure.FlaskItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;

/** Stores one fluid. Filled and emptied with buckets or pipes; an empty hand reads the level. */
public class TankBlock extends SeeThroughBlock implements EntityBlock {
    private final int buckets;

    public TankBlock(Properties properties, int buckets) {
        super(properties);
        this.buckets = buckets;
    }

    public int buckets() {
        return buckets;
    }

    /** Buckets without useless decimals: 12, or 12.5. */
    public static String amount(int millibuckets) {
        return millibuckets % 1000 == 0 ? String.valueOf(millibuckets / 1000) : String.format("%.1f", millibuckets / 1000.0F);
    }

    /** As "Water: 12/35 b". */
    public Component content(FluidStack fluid) {
        return fluid.isEmpty() ? Component.translatable("message.repalamod.tank.empty", buckets) : Component.translatable("message.repalamod.tank", fluid.getDisplayName(), amount(fluid.getAmount()), buckets);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> lines, TooltipFlag flag) {
        CompoundTag kept = BlockItem.getBlockEntityData(stack);
        lines.add(content(kept == null ? FluidStack.EMPTY : FluidStack.loadFluidStackFromNBT(kept.getCompound(TankBlockEntity.FLUID))).copy().withStyle(ChatFormatting.AQUA));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TankBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TankBlockEntity tank)) return InteractionResult.PASS;
        if (FluidUtil.getFluidHandler(player.getItemInHand(hand)).isPresent()) {
            // a flask that holds a little gives it, instead of taking more
            boolean gives = player.getItemInHand(hand).getItem() instanceof FlaskItem && !FlaskItem.fluid(player.getItemInHand(hand)).isEmpty();
            FluidActionResult given = gives && !level.isClientSide ? FluidUtil.tryEmptyContainer(player.getItemInHand(hand), tank.tank(), FlaskItem.CAPACITY, player, true) : FluidActionResult.FAILURE;
            if (given.isSuccess()) player.setItemInHand(hand, FlaskItem.exchange(player, player.getItemInHand(hand), given.getResult()));
            else if (!level.isClientSide) FluidUtil.interactWithFluidHandler(player, hand, tank.tank());
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide) player.displayClientMessage(content(tank.tank().getFluid()), true);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof TankBlockEntity tank) || tank.tank().isEmpty()) return 0;
        return 1 + (int) (14L * tank.tank().getFluidAmount() / tank.tank().getCapacity());
    }
}
