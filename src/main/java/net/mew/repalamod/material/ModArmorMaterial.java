package net.mew.repalamod.material;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

import java.util.Arrays;
import java.util.function.Supplier;

/** Protection is given from boots to helmet. The textures are textures/models/armor/{texture}_layer_1.png and _2.png. */
public enum ModArmorMaterial implements ArmorMaterial {
    AMETHYST("amethyst", 34, new int[] {2, 6, 8, 3}, 9, SoundEvents.ARMOR_EQUIP_DIAMOND, 1.1F, 0.0F, () -> ModItems.AMETHYST_INGOT.get()),
    TITANE("titane_armor", 39, new int[] {3, 5, 9, 2}, 7, SoundEvents.ARMOR_EQUIP_IRON, 1.3F, 0.0F, () -> ModItems.TITANE_INGOT.get()),
    PALADIUM("paladium_custom", 41, new int[] {3, 6, 8, 3}, 12, SoundEvents.ARMOR_EQUIP_IRON, 2.6F, 0.1F, () -> ModItems.PALADIUM_INGOT.get()),
    /** The paladium armour in the colours of a side: see Alignment. */
    ORDER("order", 41, new int[] {3, 6, 8, 3}, 12, SoundEvents.ARMOR_EQUIP_IRON, 2.6F, 0.1F, () -> ModItems.PALADIUM_INGOT.get()),
    CHAOS("chaos", 41, new int[] {3, 6, 8, 3}, 12, SoundEvents.ARMOR_EQUIP_IRON, 2.6F, 0.1F, () -> ModItems.PALADIUM_INGOT.get()),
    GREEN_PALADIUM("paladium_green_armor", 43, new int[] {3, 6, 8, 4}, 13, SoundEvents.ARMOR_EQUIP_IRON, 2.9F, 0.1F, () -> ModItems.GREEN_PALADIUM_INGOT.get()),
    /** Paladium Bedrock only. No figures are known: a little under the finished armour. */
    PROTO_PALADIUM("proto_paladium", 37, new int[] {3, 5, 8, 3}, 11, SoundEvents.ARMOR_EQUIP_IRON, 2.0F, 0.0F, () -> ModItems.RAW_PALADIUM.get()),
    PROTO_GREEN_PALADIUM("proto_green_paladium", 39, new int[] {3, 6, 8, 3}, 12, SoundEvents.ARMOR_EQUIP_IRON, 2.3F, 0.05F, () -> ModItems.RAW_GREEN_PALADIUM.get()),
    ENDIUM("endium_armor_layer", 48, new int[] {6, 5, 8, 4}, 11, SoundEvents.EMPTY, 3.2F, 0.2F, () -> ModItems.ENDIUM_INGOT.get()),
    SYMBIOTIC("corrupted", 38, new int[] {3, 4, 6, 2}, 9, SoundEvents.ARMOR_EQUIP_NETHERITE, 2.1F, 0.1F, () -> ModItems.SYMBIOTIUM.get()),
    HOOD("hoodhelmet", 4, new int[] {0, 0, 0, 0}, 1, SoundEvents.ARMOR_EQUIP_TURTLE, 0.0F, 0.0F, () -> Items.IRON_INGOT),
    /** The whole set makes peace with the undead. */
    INVOKER("invoker", 36, new int[] {3, 6, 8, 3}, 22, SoundEvents.ARMOR_EQUIP_NETHERITE, 1.5F, 0.05F, () -> ModItems.INVOKER_STONE.get()),
    MIXED_ENDIUM("mixed_endium", 45, new int[] {3, 6, 8, 5}, 12, SoundEvents.ARMOR_EQUIP_NETHERITE, 3.0F, 0.15F, () -> ModItems.MIXED_ENDIUM_INGOT.get()),
    /** The prize of the last dungeons, better than endium. The wiki gives no figures. */
    ANTIQUE("antique", 60, new int[] {6, 7, 9, 5}, 15, SoundEvents.EMPTY, 3.5F, 0.2F, () -> ModItems.ENDIUM_INGOT.get()),
    CHRISTMAS("christmas_armor", 12, new int[] {1, 4, 5, 2}, 20, SoundEvents.ARMOR_EQUIP_LEATHER, 0.0F, 0.0F, () -> Items.RED_WOOL),
    /** Two teams with the same figures: those of a team do not wound each other. */
    TOURNAMENT_BLUE("tournament_blue", 20, new int[] {3, 6, 8, 3}, 10, SoundEvents.ARMOR_EQUIP_DIAMOND, 2.0F, 0.0F, () -> ModItems.AMETHYST_INGOT.get()),
    TOURNAMENT_RED("tournament_red", 20, new int[] {3, 6, 8, 3}, 10, SoundEvents.ARMOR_EQUIP_DIAMOND, 2.0F, 0.0F, () -> ModItems.AMETHYST_INGOT.get()),
    /** The suits of the caves of Fallendor: the figures of the paladium armour, as on Paladium. See CaveArmorItem. */
    CAVES("caves", 41, new int[] {3, 6, 8, 3}, 12, SoundEvents.ARMOR_EQUIP_IRON, 2.6F, 0.1F, () -> ModItems.PALADIUM_INGOT.get()),
    /** Single pieces with a power: see LegendaryArmorItem, which has its own textures. */
    LEGENDARY("legendary", 25, new int[] {2, 5, 6, 2}, 12, SoundEvents.ARMOR_EQUIP_IRON, 0.5F, 0.0F, () -> ModItems.TITANE_INGOT.get());

    /** Same as vanilla armour: boots, leggings, chestplate, helmet. */
    private static final int[] BASE_DURABILITY = {13, 15, 16, 11};

    private final String texture;
    private final int durabilityMultiplier;
    private final int[] protection;
    private final int enchantmentValue;
    private final SoundEvent equipSound;
    private final float toughness;
    private final float knockbackResistance;
    private final Supplier<ItemLike> repairItem;

    ModArmorMaterial(String texture, int durabilityMultiplier, int[] protection, int enchantmentValue, SoundEvent equipSound,
                     float toughness, float knockbackResistance, Supplier<ItemLike> repairItem) {
        this.texture = texture;
        this.durabilityMultiplier = durabilityMultiplier;
        this.protection = protection;
        this.enchantmentValue = enchantmentValue;
        this.equipSound = equipSound;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResistance;
        this.repairItem = repairItem;
    }

    public static int baseDurability(ArmorItem.Type type) {
        return BASE_DURABILITY[type.getSlot().getIndex()];
    }

    public int totalProtection() {
        return Arrays.stream(protection).sum();
    }

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        return baseDurability(type) * durabilityMultiplier;
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return protection[type.getSlot().getIndex()];
    }

    @Override
    public int getEnchantmentValue() {
        return enchantmentValue;
    }

    @Override
    public SoundEvent getEquipSound() {
        return equipSound;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return Ingredient.of(repairItem.get());
    }

    /** The game builds the texture path from this name. */
    @Override
    public String getName() {
        return RepalamodMod.MODID + ":" + texture;
    }

    @Override
    public float getToughness() {
        return toughness;
    }

    @Override
    public float getKnockbackResistance() {
        return knockbackResistance;
    }
}
