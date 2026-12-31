package net.mew.repalamod.content.rune;

import net.mew.repalamod.content.spear.SpearItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.common.ForgeMod;

import java.util.Locale;
import java.util.function.Supplier;

/** What a rune can bring, for each of the four qualities. All the figures are choices of this mod. */
public enum RuneStat {
    DAMAGE(Gear.WEAPON, () -> Attributes.ATTACK_DAMAGE, Operation.ADDITION, 0.5, 1, 1.5, 2.5),
    ATTACK_SPEED(Gear.WEAPON, () -> Attributes.ATTACK_SPEED, Operation.MULTIPLY_BASE, 0.03, 0.05, 0.08, 0.12),
    REACH(Gear.WEAPON, ForgeMod.ENTITY_REACH, Operation.ADDITION, 0.1, 0.2, 0.3, 0.5),
    HEALTH(Gear.ARMOR, () -> Attributes.MAX_HEALTH, Operation.ADDITION, 0.5, 1, 1.5, 2),
    TOUGHNESS(Gear.ARMOR, () -> Attributes.ARMOR_TOUGHNESS, Operation.ADDITION, 0.25, 0.5, 0.75, 1.25),
    SPEED(Gear.ARMOR, () -> Attributes.MOVEMENT_SPEED, Operation.MULTIPLY_BASE, 0.01, 0.015, 0.02, 0.03),
    STEADINESS(Gear.ARMOR, () -> Attributes.KNOCKBACK_RESISTANCE, Operation.ADDITION, 0.02, 0.04, 0.06, 0.1),
    LUCK(Gear.TOOL, () -> Attributes.LUCK, Operation.ADDITION, 0.25, 0.5, 0.75, 1.25),
    LONG_ARM(Gear.TOOL, ForgeMod.BLOCK_REACH, Operation.ADDITION, 0.25, 0.5, 0.75, 1),
    /** Applied when the block is mined: it is not an attribute of the game. */
    HASTE(Gear.TOOL, null, Operation.MULTIPLY_BASE, 0.05, 0.08, 0.12, 0.2);

    public enum Gear {
        WEAPON, ARMOR, TOOL;

        /** Null when no rune holds on it. An axe is a tool here, as in the hands of a miner. */
        @org.jetbrains.annotations.Nullable
        public static Gear of(ItemStack stack) {
            if (stack.getItem() instanceof SwordItem || stack.getItem() instanceof SpearItem) return WEAPON;
            if (stack.getItem() instanceof ArmorItem) return ARMOR;
            return stack.getItem() instanceof DiggerItem || stack.getItem() instanceof AxeItem ? TOOL : null;
        }

        public EquipmentSlot slot(ItemStack stack) {
            return this == ARMOR ? LivingEntity.getEquipmentSlotForItem(stack) : EquipmentSlot.MAINHAND;
        }
    }

    public final Gear gear;
    @org.jetbrains.annotations.Nullable
    public final Supplier<Attribute> attribute;
    public final Operation operation;
    private final double[] values;

    RuneStat(Gear gear, @org.jetbrains.annotations.Nullable Supplier<Attribute> attribute, Operation operation, double... values) {
        this.gear = gear;
        this.attribute = attribute;
        this.operation = operation;
        this.values = values;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public double value(int quality) {
        return values[Math.max(0, Math.min(values.length - 1, quality))];
    }
}
