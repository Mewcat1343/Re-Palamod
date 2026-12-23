package net.mew.repalamod.item;

import net.minecraftforge.registries.ForgeRegistries;

import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.ResourceLocation;

import net.mew.repalamod.init.RepalamodModItems;

public abstract class GreenPaladiumItem extends ArmorItem {
	public GreenPaladiumItem(ArmorItem.Type type, Item.Properties properties) {
		super(new ArmorMaterial() {
			@Override
			public int getDurabilityForType(ArmorItem.Type type) {
				return new int[]{13, 15, 16, 11}[type.getSlot().getIndex()] * 43;
			}

			@Override
			public int getDefenseForType(ArmorItem.Type type) {
				return new int[]{3, 4, 7, 3}[type.getSlot().getIndex()];
			}

			@Override
			public int getEnchantmentValue() {
				return 13;
			}

			@Override
			public SoundEvent getEquipSound() {
				return ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("item.armor.equip_iron"));
			}

			@Override
			public Ingredient getRepairIngredient() {
				return Ingredient.of(new ItemStack(RepalamodModItems.GREEN_PALADIUM_INGOT.get()));
			}

			@Override
			public String getName() {
				return "green_paladium";
			}

			@Override
			public float getToughness() {
				return 2.9f;
			}

			@Override
			public float getKnockbackResistance() {
				return 0.1f;
			}
		}, type, properties);
	}

	public static class Helmet extends GreenPaladiumItem {
		public Helmet() {
			super(ArmorItem.Type.HELMET, new Item.Properties().rarity(Rarity.UNCOMMON));
		}

		@Override
		public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
			return "repalamod:textures/models/armor/paladium_green_armor_layer_1.png";
		}
	}

	public static class Chestplate extends GreenPaladiumItem {
		public Chestplate() {
			super(ArmorItem.Type.CHESTPLATE, new Item.Properties().rarity(Rarity.UNCOMMON));
		}

		@Override
		public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
			return "repalamod:textures/models/armor/paladium_green_armor_layer_1.png";
		}
	}

	public static class Leggings extends GreenPaladiumItem {
		public Leggings() {
			super(ArmorItem.Type.LEGGINGS, new Item.Properties().rarity(Rarity.UNCOMMON));
		}

		@Override
		public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
			return "repalamod:textures/models/armor/paladium_green_armor_layer_2.png";
		}
	}

	public static class Boots extends GreenPaladiumItem {
		public Boots() {
			super(ArmorItem.Type.BOOTS, new Item.Properties().rarity(Rarity.UNCOMMON));
		}

		@Override
		public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
			return "repalamod:textures/models/armor/paladium_green_armor_layer_1.png";
		}
	}
}