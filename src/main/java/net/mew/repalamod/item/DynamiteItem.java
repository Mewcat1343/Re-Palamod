package net.mew.repalamod.item;

import net.mew.repalamod.entity.DynamiteEntity;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class DynamiteItem extends Item {

    public static final float TNT_POWER = 4.0F;

    private final float power;
    private final double extraKnockback;

    public DynamiteItem() {
        this(new Item.Properties(), TNT_POWER / 2.0F, 0.0D);
    }

    protected DynamiteItem(Item.Properties properties, float power, double extraKnockback) {
        super(properties);
        this.power = power;
        this.extraKnockback = extraKnockback;
    }

    public float getPower() {
        return power;
    }

    public double getExtraKnockback() {
        return extraKnockback;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW,
                SoundSource.PLAYERS, 0.5F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
        player.getCooldowns().addCooldown(this, 10);

        if (!level.isClientSide) {
            DynamiteEntity projectile = new DynamiteEntity(level, player, stack);
            projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.2F, 1.0F);
            level.addFreshEntity(projectile);
        }

        player.awardStat(Stats.ITEM_USED.get(this));
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}