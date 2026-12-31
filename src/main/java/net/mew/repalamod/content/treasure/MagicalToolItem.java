package net.mew.repalamod.content.treasure;

import net.mew.repalamod.content.faction.FactionEvents;
import net.mew.repalamod.content.machine.DrawbridgeBlockEntity;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Turns a block a quarter of a turn, the other way when sneaking. What is made of two blocks stays in place. */
public class MagicalToolItem extends Item {
    public MagicalToolItem(Properties properties) {
        super(properties);
    }

    public static boolean canTurn(BlockState state) {
        return !state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && !state.hasProperty(BlockStateProperties.BED_PART) && !state.hasProperty(BlockStateProperties.PISTON_TYPE)
                && !state.getOptionalValue(BlockStateProperties.EXTENDED).orElse(false) && state.getOptionalValue(BlockStateProperties.CHEST_TYPE).orElse(ChestType.SINGLE) == ChestType.SINGLE;
    }

    /** Before the block itself: the machines would open their screen. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (player == null || !Profiles.of(level).is(Toggle.GADGETS) || !canTurn(state) || level.getBlockEntity(pos) instanceof DrawbridgeBlockEntity bridge && bridge.extended() > 0 || state.getDestroySpeed(level, pos) < 0.0F) return InteractionResult.PASS;
        BlockState turned = state.rotate(level, pos, player.isSecondaryUseActive() ? Rotation.COUNTERCLOCKWISE_90 : Rotation.CLOCKWISE_90);
        if (turned == state || !turned.canSurvive(level, pos) || !FactionEvents.mayBuild(player, level, pos) || !player.mayUseItemAt(pos, context.getClickedFace(), stack)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            level.setBlockAndUpdate(pos, turned);
            level.playSound(null, pos, SoundEvents.SPYGLASS_USE, SoundSource.BLOCKS, 1.0F, 1.3F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".info").withStyle(ChatFormatting.GRAY));
    }
}
