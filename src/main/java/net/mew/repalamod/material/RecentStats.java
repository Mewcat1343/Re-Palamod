package net.mew.repalamod.material;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Map;

/**
 * Figures of the official wiki, used instead of those of the mod when {@link Toggle#RECENT_STATS} is on. The wiki gives
 * the protection of a whole set only: it is shared between the pieces like in the set of the mod.
 */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class RecentStats {
    private record Armor(int durabilityMultiplier, double protection) {}

    private static final Map<ModArmorMaterial, Armor> ARMOR = Map.of(
            ModArmorMaterial.AMETHYST, new Armor(170, 18), ModArmorMaterial.TITANE, new Armor(200, 19),
            ModArmorMaterial.ORDER, new Armor(260, 21.5), ModArmorMaterial.CHAOS, new Armor(260, 21.5),
            ModArmorMaterial.PALADIUM, new Armor(260, 21.5), ModArmorMaterial.GREEN_PALADIUM, new Armor(300, 21.5),
            ModArmorMaterial.ENDIUM, new Armor(400, 21.5));
    private static final float ENDIUM_PICKAXE_SPEED = 40;

    /** Built on first use: the items do not exist yet when this class loads. */
    private static final class Tables {
        private static final Map<Item, Integer> DURABILITY = Map.of(
                ModItems.TITANE_FASTSWORD.get(), 1000, ModItems.PALADIUM_BROADSWORD.get(), 3000, ModItems.CAPTURE_SWORD.get(), 32,
                ModItems.ENDIUM_PICKAXE.get(), 4999, ModItems.PALADIUM_BOW.get(), 900, ModItems.PALADIUM_FISHING_ROD.get(), 128);
        private static final Map<Item, Double> DAMAGE = Map.of(
                ModItems.AMETHYST_SWORD.get(), 7.0, ModItems.TITANE_SWORD.get(), 7.5, ModItems.PALADIUM_SWORD.get(), 10.0,
                ModItems.GREEN_PALADIUM_SWORD.get(), 10.0, ModItems.ENDIUM_SWORD.get(), 11.3,
                ModItems.TITANE_FASTSWORD.get(), 5.0, ModItems.PALADIUM_FASTSWORD.get(), 7.0, ModItems.PALADIUM_BROADSWORD.get(), 9.0);
    }

    private RecentStats() {}

    public static boolean on() {
        return Profiles.current().is(Toggle.RECENT_STATS);
    }

    public static int durability(Item item, int classic) {
        if (!on()) return classic;
        if (item instanceof ArmorItem armor && armor.getMaterial() instanceof ModArmorMaterial material && ARMOR.containsKey(material)) {
            return ModArmorMaterial.baseDurability(armor.getType()) * ARMOR.get(material).durabilityMultiplier;
        }
        return Tables.DURABILITY.getOrDefault(item, classic);
    }

    /** {@code classic} is 1 on a block the tool is not made for. */
    public static float miningSpeed(Item item, float classic) {
        return classic > 1 && on() && item == ModItems.ENDIUM_PICKAXE.get() ? ENDIUM_PICKAXE_SPEED : classic;
    }

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        if (!on() || event.getItemStack().hasTag() && event.getItemStack().getTag().contains("AttributeModifiers")) return;
        Item item = event.getItemStack().getItem();
        if (item instanceof ArmorItem armor) {
            if (armor.getEquipmentSlot() == event.getSlotType() && armor.getMaterial() instanceof ModArmorMaterial material && ARMOR.containsKey(material)) {
                replace(event, Attributes.ARMOR, armor.getDefense() * ARMOR.get(material).protection / material.totalProtection());
            }
            return;
        }
        Double damage = Tables.DAMAGE.get(item);
        // A player already hits for 1 without a weapon.
        if (damage != null) replace(event, Attributes.ATTACK_DAMAGE, damage - 1);
    }

    /** Keeps the id of each modifier: the game recognises the base damage of a weapon by it. */
    private static void replace(ItemAttributeModifierEvent event, Attribute attribute, double amount) {
        for (AttributeModifier old : List.copyOf(event.getOriginalModifiers().get(attribute))) {
            event.removeModifier(attribute, old);
            event.addModifier(attribute, new AttributeModifier(old.getId(), old.getName(), amount, old.getOperation()));
        }
    }
}
