package net.mew.repalamod.content.legendary;

import net.mew.repalamod.material.ToolMaterial;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Slow on everything but obsidian and what is as hard. */
public class ObsidianPickaxeItem extends PickaxeItem {
    private static final float OBSIDIAN_SPEED = 300.0F, OBSIDIAN_RESISTANCE = 1200.0F;

    public ObsidianPickaxeItem(Properties properties) {
        super(ToolMaterial.AMETHYST.tier(600, 3.0F, 2.0F, 10), 1, -2.8F, properties);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        float speed = super.getDestroySpeed(stack, state);
        return speed > 1.0F && (state.is(Tags.Blocks.OBSIDIAN) || state.getBlock().getExplosionResistance() >= OBSIDIAN_RESISTANCE) ? OBSIDIAN_SPEED : speed;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".info").withStyle(ChatFormatting.GRAY));
    }
}
