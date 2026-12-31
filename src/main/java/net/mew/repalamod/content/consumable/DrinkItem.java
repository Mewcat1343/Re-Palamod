package net.mew.repalamod.content.consumable;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** Drunk like a potion. Gives back what {@code craftRemainder} says. */
public class DrinkItem extends Item {
    private final Consumer<ServerPlayer> onDrunk;

    public DrinkItem(Properties properties, Consumer<ServerPlayer> onDrunk) {
        super(properties);
        this.onDrunk = onDrunk;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack container = getCraftingRemainingItem(stack);
        if (entity instanceof ServerPlayer player) {
            onDrunk.accept(player);
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        if (!(entity instanceof Player player) || player.getAbilities().instabuild) return stack;
        stack.shrink(1);
        if (stack.isEmpty()) return container;
        if (!level.isClientSide && !container.isEmpty() && !player.getInventory().add(container)) player.drop(container, false);
        return stack;
    }
}
