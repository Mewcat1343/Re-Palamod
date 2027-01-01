package net.mew.repalamod.content.consumable;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Crushed in the hand, gives its experience at once. The whole stack while sneaking. */
public class XpBerryItem extends Item {
    private static final int LEAST = 3, MORE = 5;

    public XpBerryItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack berries = player.getItemInHand(hand);
        int count = player.isShiftKeyDown() ? berries.getCount() : 1, xp = 0;
        if (!level.isClientSide) {
            for (int i = 0; i < count; i++) xp += LEAST + level.random.nextInt(MORE);
            player.giveExperiencePoints(xp);
            level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.4F, 0.8F + level.random.nextFloat() * 0.5F);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        if (!player.getAbilities().instabuild) berries.shrink(count);
        return InteractionResultHolder.sidedSuccess(berries, level.isClientSide);
    }
}
