package net.mew.repalamod.content.legendary;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** One effect at random: most are good. */
public class LuckyBeansItem extends Item {
    private static final MobEffect[] EFFECTS = {MobEffects.MOVEMENT_SPEED, MobEffects.DIG_SPEED, MobEffects.DAMAGE_BOOST, MobEffects.REGENERATION, MobEffects.JUMP,
            MobEffects.NIGHT_VISION, MobEffects.LUCK, MobEffects.ABSORPTION, MobEffects.LEVITATION, MobEffects.CONFUSION};

    public LuckyBeansItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        if (!level.isClientSide) {
            MobEffect effect = EFFECTS[eater.getRandom().nextInt(EFFECTS.length)];
            boolean good = effect.isBeneficial();
            eater.addEffect(new MobEffectInstance(effect, good ? 900 : 100, good ? 1 : 0));
        }
        return super.finishUsingItem(stack, level, eater);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".info").withStyle(ChatFormatting.GRAY));
    }
}
