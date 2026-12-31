package net.mew.repalamod.content.block;

import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

/** Rich but dangerous: one time out of three it blows up in the face of the miner. Silk touch keeps it quiet. */
public class UnstableOreBlock extends OreBlock {
    private static final float CHANCE = 1.0F / 3.0F, POWER = 2.2F;

    public UnstableOreBlock(Properties properties) {
        super(properties, 3, 8);
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, @Nullable BlockEntity entity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, entity, tool);
        if (level.isClientSide || player.isCreative() || EnchantmentHelper.hasSilkTouch(tool) || !Profiles.of(level).is(Toggle.SPECIAL_TNT)) return;
        // it wounds, but leaves the tunnel and what fell in it
        if (level.random.nextFloat() < CHANCE) level.explode(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, POWER, Level.ExplosionInteraction.NONE);
    }
}
