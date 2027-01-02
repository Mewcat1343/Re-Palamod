package net.mew.repalamod.content.legendary;

import net.mew.repalamod.material.ToolMaterial;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Never breaks and grows with what it mines: faster at each of its 20 levels, luckier every four, until nothing but bedrock holds for more than one blow. */
public class GodPickaxeItem extends PickaxeItem {
    public enum Upgrade {
        /** Smelts what is mined. */
        SMELT(5),
        /** Three by three, like the hammers. */
        WIDE(15);

        public final int level;

        Upgrade(int level) {
            this.level = level;
        }

        private String tag() {
            return "God" + name();
        }
    }

    public static final int MAX_LEVEL = 20;
    private static final String MINED = "Mined";
    private static final float FIRST_SPEED = 8.0F, GROWTH = 1.25F, ONE_BLOW = 1_000_000.0F;
    private static final int BLOCKS = 15;

    public GodPickaxeItem(Properties properties) {
        // no uses: it cannot be damaged
        super(ToolMaterial.ENDIUM.tier(0, FIRST_SPEED, 3.0F, 0), 1, -2.8F, properties);
    }

    /** Blocks to mine, from the start, to reach a level. The last asks for 102 885. */
    public static int needed(int level) {
        return BLOCKS * (level - 1) * (level - 1) * (level - 1);
    }

    public static int mined(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt(MINED) : 0;
    }

    public static void setMined(ItemStack stack, int mined) {
        stack.getOrCreateTag().putInt(MINED, mined);
    }

    public static int level(ItemStack stack) {
        int level = 1, mined = mined(stack);
        while (level < MAX_LEVEL && mined >= needed(level + 1)) level++;
        return level;
    }

    public static boolean has(ItemStack stack, Upgrade upgrade) {
        return stack.getItem() instanceof GodPickaxeItem && stack.hasTag() && stack.getTag().getBoolean(upgrade.tag());
    }

    /** False when it is already there or when the pickaxe is too young. */
    public static boolean add(ItemStack stack, Upgrade upgrade) {
        if (!(stack.getItem() instanceof GodPickaxeItem) || has(stack, upgrade) || level(stack) < upgrade.level) return false;
        stack.getOrCreateTag().putBoolean(upgrade.tag(), true);
        return true;
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        int level = level(stack);
        if (level == MAX_LEVEL) return ONE_BLOW;
        float speed = super.getDestroySpeed(stack, state);
        return speed > 1.0F ? FIRST_SPEED * (float) Math.pow(GROWTH, level - 1) : speed;
    }

    /** At its last level, earth, wood and webs give way like stone. */
    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return level(stack) == MAX_LEVEL || super.isCorrectToolForDrops(stack, state);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        if (level.isClientSide || state.getDestroySpeed(level, pos) <= 0.0F || !isCorrectToolForDrops(stack, state) || !Profiles.of(level).is(Toggle.LEGENDARY_GEAR)) return true;
        int before = level(stack), mined = mined(stack);
        if (mined < needed(MAX_LEVEL)) setMined(stack, mined + 1);
        if (level(stack) > before && miner instanceof Player player) {
            player.displayClientMessage(Component.translatable("message.repalamod.god_pickaxe", level(stack)).withStyle(ChatFormatting.GOLD), true);
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.2F);
        }
        return true;
    }

    private static int luck(ItemStack stack) {
        return level(stack) / 4;
    }

    @Override
    public int getEnchantmentLevel(ItemStack stack, Enchantment enchantment) {
        int base = super.getEnchantmentLevel(stack, enchantment);
        return enchantment == Enchantments.BLOCK_FORTUNE ? Math.max(base, luck(stack)) : base;
    }

    @Override
    public Map<Enchantment, Integer> getAllEnchantments(ItemStack stack) {
        Map<Enchantment, Integer> all = super.getAllEnchantments(stack);
        if (luck(stack) > 0) all.merge(Enchantments.BLOCK_FORTUNE, luck(stack), Math::max);
        return all;
    }

    /** The count changes at each block: the hand must not start again. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !newStack.is(this);
    }

    @Override
    public boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) {
        return !newStack.is(this);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> lines, TooltipFlag flag) {
        int level = level(stack);
        lines.add(Component.translatable("tooltip.repalamod.god_pickaxe.level", level, MAX_LEVEL).withStyle(ChatFormatting.GOLD));
        if (level < MAX_LEVEL) lines.add(Component.translatable("tooltip.repalamod.god_pickaxe.next", mined(stack) - needed(level), needed(level + 1) - needed(level)).withStyle(ChatFormatting.GRAY));
        else lines.add(Component.translatable("tooltip.repalamod.god_pickaxe.last").withStyle(ChatFormatting.LIGHT_PURPLE));
        if (luck(stack) > 0) lines.add(Component.translatable("tooltip.repalamod.god_pickaxe.luck", luck(stack)).withStyle(ChatFormatting.BLUE));
        for (Upgrade upgrade : Upgrade.values()) {
            String key = "tooltip.repalamod.god_pickaxe." + upgrade.name().toLowerCase(Locale.ROOT);
            if (has(stack, upgrade)) lines.add(Component.translatable(key).withStyle(ChatFormatting.BLUE));
        }
    }
}
