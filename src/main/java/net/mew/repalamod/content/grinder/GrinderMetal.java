package net.mew.repalamod.content.grinder;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Map;

/** The metals the Grinder can melt. Its tank holds one of them at a time. */
public enum GrinderMetal implements StringRepresentable {
    PALADIUM(ModItems.PALADIUM_INGOT, 0xFFEF3926),
    GREEN_PALADIUM(ModItems.GREEN_PALADIUM_INGOT, 0xFF37D45A),
    AMETHYST(ModItems.AMETHYST_INGOT, 0xFFC93FE8),
    TITANE(ModItems.TITANE_INGOT, 0xFF9A958C);

    private static final Map<String, Integer> PARTS = Map.ofEntries(Map.entry("ingot", 1), Map.entry("block", 9), Map.entry("helmet", 5),
            Map.entry("chestplate", 8), Map.entry("leggings", 7), Map.entry("boots", 4), Map.entry("sword", 2), Map.entry("broadsword", 4),
            Map.entry("fastsword", 2), Map.entry("pickaxe", 3), Map.entry("axe", 3), Map.entry("shovel", 1), Map.entry("radius_hoe", 2),
            Map.entry("hammer", 6), Map.entry("excavator", 5));

    /** These two are also made at a crafting table, for less metal: they must not give back more than that. */
    private static final Map<String, Integer> CRAFTED = Map.of("fastsword", 1, "excavator", 3);

    private final RegistryObject<Item> ingot;
    private final int color;

    GrinderMetal(RegistryObject<Item> ingot, int color) {
        this.ingot = ingot;
        this.color = color;
    }

    /** In the gauge of the screen. */
    public int color() {
        return color;
    }

    public Item ingot() {
        return ingot.get();
    }

    /** Number saved in the world and sent to the screen: 0 means an empty tank. */
    public int index() {
        return ordinal() + 1;
    }

    @Nullable
    public static GrinderMetal byIndex(int index) {
        return index > 0 && index <= values().length ? values()[index - 1] : null;
    }

    @Nullable
    public static GrinderMetal of(ItemStack stack) {
        for (GrinderMetal metal : values()) {
            if (metal.meltsInto(stack) > 0) return metal;
        }
        return null;
    }

    /**
     * Ingots this stack melts into, one item at a time: a new piece of gear gives back what it was made of, a worn one
     * less, and nothing at all once too worn. 0 for what this metal has nothing to do with.
     */
    public int meltsInto(ItemStack stack) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (stack.isEmpty() || id == null || !id.getNamespace().equals(RepalamodMod.MODID)) return 0;
        String prefix = getSerializedName() + "_";
        if (!id.getPath().startsWith(prefix)) return 0;
        String part = id.getPath().substring(prefix.length()).replace("armor_", "");
        int ingots = PARTS.getOrDefault(part, 0);
        if (this == AMETHYST || this == TITANE) ingots = CRAFTED.getOrDefault(part, ingots);
        return stack.isDamageableItem() ? ingots * (stack.getMaxDamage() - stack.getDamageValue()) / stack.getMaxDamage() : ingots;
    }

    @Nullable
    public static GrinderMetal byName(String name) {
        for (GrinderMetal metal : values()) {
            if (metal.getSerializedName().equals(name)) return metal;
        }
        return null;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
