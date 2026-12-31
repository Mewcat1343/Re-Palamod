package net.mew.repalamod.content.modifier;

import net.mew.repalamod.registry.ModItems;
import net.mew.repalamod.registry.ModTags;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.RegistryObject;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public enum Modifier {
    AUTOREPAIR(ModItems.AUTO_REPAIR_MODIFIER, 1),
    DAMAGE(ModItems.DAMAGE_MODIFIER, 3),
    FLAME(ModItems.FLAME_MODIFIER, 1),
    FORTUNE(ModItems.FORTUNE_MODIFIER, 3),
    KNOCKBACK(ModItems.KNOCKBACK_MODIFIER, 2),
    SMELT(ModItems.SMELT_MODIFIER, 1),
    SPEED(ModItems.SPEED_MODIFIER, 3),
    MORE_UPGRADE(ModItems.MORE_UPGRADE_MODIFIER, 2);

    private final RegistryObject<Item> item;
    /** How many of them one tool takes. */
    public final int max;

    Modifier(RegistryObject<Item> item, int max) {
        this.item = item;
        this.max = max;
    }

    public boolean expandsSlots() {
        return this == MORE_UPGRADE;
    }

    /** Broadswords take what helps in a fight, hammers and excavators the rest. */
    public boolean fits(ItemStack tool) {
        boolean fight = this == DAMAGE || this == FLAME || this == KNOCKBACK;
        return this == MORE_UPGRADE || fight == tool.is(ModTags.BROADSWORDS);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("modifier.repalamod." + id());
    }

    public Item item() {
        return item.get();
    }

    @Nullable
    public static Modifier of(ItemStack stack) {
        for (Modifier modifier : values()) {
            if (stack.is(modifier.item())) return modifier;
        }
        return null;
    }
}
