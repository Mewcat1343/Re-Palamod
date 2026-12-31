package net.mew.repalamod.content.armor;

import net.mew.repalamod.client.armor.JetpackModel;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.ForgeHooks;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/** Flies while the jump key is held and there is fuel: whatever burns, put on it with a right click in the inventory. */
public class JetpackItem extends LegendaryArmorItem {
    /** In ticks of flight: two minutes. */
    public static final int TANK = 2400;
    /** A piece of coal burns 1600 ticks and gives four seconds of flight. */
    private static final int BURN_PER_TICK = 20;
    private static final String FUEL = "Fuel";

    public JetpackItem(ArmorMaterial material, Properties properties) {
        super(material, Type.CHESTPLATE, 600, "jetpack", properties);
    }

    public static int fuel(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt(FUEL) : 0;
    }

    public static void setFuel(ItemStack stack, int fuel) {
        stack.getOrCreateTag().putInt(FUEL, Math.max(0, Math.min(TANK, fuel)));
    }

    /** Takes what the tank can hold. Things that leave something behind, like a bucket, are refused. */
    public static boolean refuel(ItemStack stack, ItemStack fuel) {
        int each = fuel.hasCraftingRemainingItem() ? 0 : ForgeHooks.getBurnTime(fuel, null) / BURN_PER_TICK;
        if (each <= 0) return false;
        int used = Math.min(fuel.getCount(), (TANK - fuel(stack) + each - 1) / each);
        if (used <= 0) return false;
        setFuel(stack, fuel(stack) + used * each);
        fuel.shrink(used);
        return true;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess cursor) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player) || !refuel(stack, other)) return false;
        player.playSound(SoundEvents.FIRECHARGE_USE, 0.5F, 0.6F);
        return true;
    }

    /** The bar shows the tank. */
    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * fuel(stack) / TANK);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xFF8A1F;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(Component.translatable("tooltip.repalamod.jetpack", fuel(stack) / 20, TANK / 20).withStyle(ChatFormatting.GOLD));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(JetpackModel.EXTENSIONS);
    }
}
