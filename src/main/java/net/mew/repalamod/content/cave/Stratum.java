package net.mew.repalamod.content.cave;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/** The five strata of the caves of Fallendor. From the third on, the air, the water or the heat kill without the right gear. */
public enum Stratum {
    PLAINS(0xFF6CC24A, 14, 25), STONE(0xFFB0B0B8, -4, 25), TOXIC(0xFF7CE22F, -20, 20), AQUATIC(0xFF4A8CFF, -32, 15), VOLCANIC(0xFFFF7A1A, -51, 15);

    /** Of the title and of the display. */
    public final int color;
    /** Height of the ground of its caverns, and how often they come among the caverns. */
    final int floor, weight;
    public final ResourceKey<Biome> biome = ResourceKey.create(Registries.BIOME, RepalamodMod.id("fallendor_" + id()));

    Stratum(int color, int floor, int weight) {
        this.color = color;
        this.floor = floor;
        this.weight = weight;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component title() {
        return Component.translatable("biome.repalamod.fallendor_" + id());
    }

    @Nullable
    public static Stratum of(Holder<Biome> biome) {
        for (Stratum stratum : values()) if (biome.is(stratum.biome)) return stratum;
        return null;
    }

    /** What has to be worn there, helmet first; empty where nothing is needed. */
    public List<RegistryObject<Item>> gear() {
        return switch (this) {
            case TOXIC -> List.of(ModItems.GAS_MASK);
            case AQUATIC -> List.of(ModItems.DIVING_HELMET, ModItems.DIVING_CHESTPLATE, ModItems.DIVING_LEGGINGS, ModItems.DIVING_BOOTS);
            case VOLCANIC -> List.of(ModItems.THERMAL_HELMET, ModItems.THERMAL_CHESTPLATE, ModItems.THERMAL_LEGGINGS, ModItems.THERMAL_BOOTS);
            default -> List.of();
        };
    }

    /** What that gear uses up, one every five minutes. */
    @Nullable
    public Item supply() {
        return switch (this) {
            case TOXIC -> ModItems.FILTER.get();
            case AQUATIC -> ModItems.OXYGEN_BOTTLE.get();
            case VOLCANIC -> ModItems.COOLANT_CELL.get();
            default -> null;
        };
    }
}
