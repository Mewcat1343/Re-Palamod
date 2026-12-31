package net.mew.repalamod.content.armor;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.mew.repalamod.RepalamodMod;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/** A single piece with a power of its own, a picture of its own and a line that explains it. The powers are in {@link LegendaryArmors}. */
public class LegendaryArmorItem extends ArmorItem {
    public record Bonus(Supplier<Attribute> attribute, double amount, AttributeModifier.Operation operation) {}

    private final String texture;
    private final int durability;
    private final Bonus[] bonuses;
    /** Forge registers its attributes after the items: this map waits for the first use. */
    @Nullable
    private Multimap<Attribute, AttributeModifier> attributes;

    public LegendaryArmorItem(ArmorMaterial material, Type type, int durability, String texture, Properties properties, Bonus... bonuses) {
        super(material, type, properties);
        this.texture = RepalamodMod.MODID + ":textures/models/armor/" + texture + ".png";
        this.durability = durability;
        this.bonuses = bonuses;
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return durability;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, @Nullable String type) {
        return texture;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != type.getSlot() || bonuses.length == 0) return super.getDefaultAttributeModifiers(slot);
        if (attributes == null) {
            ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
            builder.putAll(super.getDefaultAttributeModifiers(slot));
            for (int i = 0; i < bonuses.length; i++) {
                UUID id = UUID.nameUUIDFromBytes((texture + i).getBytes(StandardCharsets.UTF_8));
                builder.put(bonuses[i].attribute.get(), new AttributeModifier(id, "Legendary armor", bonuses[i].amount, bonuses[i].operation));
            }
            attributes = builder.build();
        }
        return attributes;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".info").withStyle(ChatFormatting.GRAY));
    }
}
