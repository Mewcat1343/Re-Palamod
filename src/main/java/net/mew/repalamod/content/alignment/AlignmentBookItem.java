package net.mew.repalamod.content.alignment;

import net.mew.repalamod.content.hub.Hub;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Opens the page where a side is chosen. */
public class AlignmentBookItem extends Item {
    public AlignmentBookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            if (!Profiles.current().is(Toggle.ALIGNMENT)) return InteractionResultHolder.fail(stack);
            Hub.open.accept(Hub.Page.ALIGNMENT);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
