package net.mew.repalamod.content.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Worth three bookshelves next to an enchanting table: a choice of this mod. */
public class MysticalBookshelfBlock extends Block {
    public MysticalBookshelfBlock(Properties properties) {
        super(properties);
    }

    @Override
    public float getEnchantPowerBonus(BlockState state, LevelReader level, BlockPos pos) {
        return 3.0F;
    }
}
