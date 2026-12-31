package net.mew.repalamod.content.armor;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.client.armor.AntiqueArmorModel;
import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.material.ModArmorMaterial;
import net.mew.repalamod.registry.ModItems;
import net.mew.repalamod.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/** The last prize of the dungeons. Grey piece by piece, it wakes up once the whole set is worn. */
public class AntiqueArmorItem extends ArmorItem {
    private static final String TEXTURE = RepalamodMod.MODID + ":textures/models/armor/antique.png";

    public AntiqueArmorItem(Type type, Properties properties) {
        super(ModArmorMaterial.ANTIQUE, type, properties);
    }

    /** As on Paladium, each dungeon keeps one piece. */
    @Nullable
    public static Item keptBy(BossKind guardian) {
        return switch (guardian) {
            case NIMBRIA -> ModItems.ANTIQUE_HELMET.get();
            case MANELIOS -> ModItems.ANTIQUE_CHESTPLATE.get();
            case VITALYS -> ModItems.ANTIQUE_LEGGINGS.get();
            case TALIKUS -> ModItems.ANTIQUE_BOOTS.get();
            default -> null;
        };
    }

    public static boolean isWhole(LivingEntity wearer) {
        for (ItemStack stack : wearer.getArmorSlots()) if (!(stack.getItem() instanceof AntiqueArmorItem)) return false;
        return true;
    }

    @Override
    public SoundEvent getEquipSound() {
        return ModSounds.ANTIQUE_ARMOR_EQUIP.get();
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, @Nullable String type) {
        return TEXTURE;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.repalamod.antique_armor").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(AntiqueArmorModel.EXTENSIONS);
    }
}
