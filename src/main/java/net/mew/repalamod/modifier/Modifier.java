package net.mew.repalamod.modifier;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Locale;

public enum Modifier {
    AUTOREPAIR("auto_repair_modifier"),
    FLAME("flame_modifier"),
    FORTUNE("fortune_modifier"),
    KNOCKBACK("knockback_modifier"),
    SMELT("smelt_modifier"),
    SPEED("speed_modifier"),
    MORE_UPGRADE("more_upgrade_modifier");

    public final String itemPath;

    Modifier(String itemPath) {
        this.itemPath = itemPath;
    }

    public boolean expandsSlots() {
        return this == MORE_UPGRADE;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("modifier.repalamod." + id());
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