package net.mew.repalamod.modifier;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Locale;

public enum Modifier {
    AUTOREPAIR("autorepair_modifier", "Auto Repair"),
    FLAME("flame_modifier", "Flame"),
    FORTUNE("fortune_modifier", "Fortune"),
    KNOCKBACK("knockback_modifier", "Knockback"),
    SMELT("smelt_modifier", "Smelt"),
    SPEED("speed_modifier", "Speed"),
    MORE_UPGRADE("more_upgrade_modifier", "More Upgrade");

    public final String itemPath;
    public final String display;

    Modifier(String itemPath, String display) {
        this.itemPath = itemPath;
        this.display = display;
    }

    public boolean expandsSlots() {
        return this == MORE_UPGRADE;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Modifier of(ItemStack stack) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key == null || !"repalamod".equals(key.getNamespace())) return null;
        for (Modifier modifier : values()) {
            if (modifier.itemPath.equals(key.getPath())) return modifier;
        }
        return null;
    }
}