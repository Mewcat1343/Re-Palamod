package net.mew.repalamod.content.legendary;

import net.mew.repalamod.material.ToolMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;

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
}
