package net.mew.repalamod.content.treasure;

import net.mew.repalamod.content.faction.FactionEvents;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Bone meal for a whole square of crops. On anything else it acts on the block aimed at only. */
public class PollenItem extends Item {
    private final int radius;

    public PollenItem(Properties properties, int radius) {
        super(properties);
        this.radius = radius;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !Profiles.of(context.getLevel()).is(Toggle.GADGETS)) return InteractionResult.PASS;
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        BlockPos center = context.getClickedPos();
        int reach = level.getBlockState(center).getBlock() instanceof CropBlock ? radius : 0, grown = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-reach, 0, -reach), center.offset(reach, 0, reach))) {
            if (reach > 0 && !(level.getBlockState(pos).getBlock() instanceof CropBlock)) continue;
            if (!FactionEvents.mayBuild(player, level, pos) || !player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) continue;
            // a copy, for bone meal takes one item for each plant
            if (!BoneMealItem.applyBonemeal(new ItemStack(this), level, pos, player)) continue;
            level.levelEvent(1505, pos, 0);
            grown++;
        }
        if (grown == 0) return InteractionResult.FAIL;
        if (!player.getAbilities().instabuild) context.getItemInHand().shrink(1);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.repalamod.pollen", 2 * radius + 1, 2 * radius + 1).withStyle(ChatFormatting.GRAY));
    }
}
