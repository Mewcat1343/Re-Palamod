package net.mew.repalamod.content.cave;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.client.armor.GeoArmorModel;
import net.mew.repalamod.material.ModArmorMaterial;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/** A gas mask, a diving suit or a thermal suit: as strong as paladium, and what keeps its wearer alive in a stratum. */
public class CaveArmorItem extends ArmorItem {
    /** Seconds that one filter, bottle or cell lasts. */
    public static final int CHARGE = 300;
    private static final String LEFT = "Charge";

    /** Under textures/models/armor and geo. */
    private final String set;

    public CaveArmorItem(String set, Type type, Properties properties) {
        super(ModArmorMaterial.CAVES, type, properties);
        this.set = set;
    }

    /** Seconds left in this mask or helmet. */
    public static int charge(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt(LEFT) : 0;
    }

    static void charge(ItemStack stack, int seconds) {
        stack.getOrCreateTag().putInt(LEFT, seconds);
    }

    public static String time(int seconds) {
        return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        if (type == Type.HELMET) lines.add(Component.translatable("cave.repalamod.charge", time(charge(stack))).withStyle(ChatFormatting.AQUA));
    }

    /** The clock of its charge runs in its tag: the hand must not move for that. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack old, ItemStack now, boolean slotChanged) {
        return slotChanged || !old.is(now.getItem());
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, @Nullable String type) {
        return RepalamodMod.MODID + ":textures/models/armor/" + set + ".png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(GeoArmorModel.cave(() -> set));
    }
}
