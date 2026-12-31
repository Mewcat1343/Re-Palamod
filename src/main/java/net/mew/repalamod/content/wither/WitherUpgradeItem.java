package net.mew.repalamod.content.wither;

import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/** Used on a Wither, once for each upgrade. */
public class WitherUpgradeItem extends Item {
    public enum Upgrade {
        RESISTANCE, FURTIVE, SLIMY;

        private String tag() {
            return "repalamod_wither_" + name().toLowerCase(Locale.ROOT);
        }

        public boolean on(LivingEntity wither) {
            return wither.getPersistentData().getBoolean(tag());
        }

        /** Returns false when the Wither already has it. */
        public boolean apply(WitherBoss wither) {
            if (on(wither)) return false;
            wither.getPersistentData().putBoolean(tag(), true);
            if (this == RESISTANCE) wither.getAttribute(Attributes.ARMOR).setBaseValue(wither.getAttributeBaseValue(Attributes.ARMOR) + 8.0D);
            if (this == FURTIVE) {
                wither.setSilent(true);
                wither.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, MobEffectInstance.INFINITE_DURATION, 0, false, false));
            }
            return true;
        }
    }

    private final Upgrade upgrade;

    public WitherUpgradeItem(Properties properties, Upgrade upgrade) {
        super(properties);
        this.upgrade = upgrade;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof WitherBoss wither) || !Profiles.of(player.level()).is(Toggle.WITHER_GEMS)) return InteractionResult.PASS;
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        if (!upgrade.apply(wither)) return InteractionResult.FAIL;
        wither.playSound(SoundEvents.SMITHING_TABLE_USE, 1.0F, 0.7F);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".help").withStyle(ChatFormatting.GRAY));
    }
}
