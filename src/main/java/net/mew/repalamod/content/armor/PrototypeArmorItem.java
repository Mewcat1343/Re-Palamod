package net.mew.repalamod.content.armor;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.client.armor.GeoArmorModel;
import net.mew.repalamod.material.ModArmorMaterial;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import javax.annotation.Nullable;
import java.util.function.Consumer;

/** The first shape of the paladium armour, forged from the raw ore on Paladium Bedrock. */
public class PrototypeArmorItem extends ArmorItem {
    private final String texture;

    public PrototypeArmorItem(ModArmorMaterial material, Type type, Properties properties) {
        super(material, type, properties);
        texture = RepalamodMod.MODID + ":textures/models/armor/" + (material == ModArmorMaterial.PROTO_GREEN_PALADIUM ? "proto_green_paladium_armor" : "proto_paladium_armor") + ".png";
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, @Nullable String type) {
        return texture;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(GeoArmorModel.PROTOTYPE);
    }
}
