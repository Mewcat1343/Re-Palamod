package net.mew.repalamod.content.legendary;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.mew.repalamod.content.tool.ModSwordItem;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.lucky.LuckyOpenings;
import net.mew.repalamod.content.lucky.LuckyPool;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Each hit draws the strength of the next one, which the colour of the blade shows. */
public class LuckySwordItem extends ModSwordItem {
    /** Added to the damage of the sword. */
    private static final double[] LUCK = {-3.0D, 0.0D, 2.0D, 6.0D};
    private static final String TAG = "Luck";
    private final float attackSpeed;

    public LuckySwordItem(Tier tier, float attackSpeed, Properties properties) {
        super(tier, 3, attackSpeed, properties);
        this.attackSpeed = attackSpeed;
    }

    /** From 0, unlucky, to 3. */
    public static int luck(ItemStack stack) {
        return stack.hasTag() && stack.getTag().contains(TAG) ? Math.max(0, Math.min(3, stack.getTag().getInt(TAG))) : 1;
    }

    public static void setLuck(ItemStack stack, int luck) {
        stack.getOrCreateTag().putInt(TAG, luck);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.level().isClientSide && Profiles.of(attacker.level()).is(Toggle.LEGENDARY_GEAR)) {
            setLuck(stack, attacker.getRandom().nextInt(4));
            if (target instanceof ServerPlayer victim && victim.isAlive() && !victim.isCreative() && Profiles.server().is(Toggle.LUCKY_BLOCKS)) {
                LuckyOpenings.run(victim, victim.blockPosition(), LuckyPool.PALADIUM.draw(victim.getRandom(), false), RepalamodMod.id("lucky/paladium_lucky_block"));
            }
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        if (slot != EquipmentSlot.MAINHAND) return super.getAttributeModifiers(slot, stack);
        return ImmutableMultimap.of(
                Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", getDamage() + LUCK[luck(stack)], AttributeModifier.Operation.ADDITION),
                Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", attackSpeed, AttributeModifier.Operation.ADDITION));
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !newStack.is(this);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(Component.translatable(getDescriptionId() + ".info").withStyle(ChatFormatting.GRAY));
    }
}
