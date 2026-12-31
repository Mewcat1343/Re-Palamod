package net.mew.repalamod.content.expedition;

import net.mew.repalamod.registry.ModItems;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/** Powers that last until the end of the expedition. Taken twice, they add up. */
public enum Boost {
    STRENGTH(Rarity.COMMON, () -> Items.IRON_SWORD), ARMOR(Rarity.COMMON, () -> Items.SHIELD), SPEED(Rarity.COMMON, () -> Items.SUGAR), GREED(Rarity.COMMON, () -> Items.EMERALD),
    VITALITY(Rarity.RARE, () -> Items.GOLDEN_APPLE), THORNS(Rarity.RARE, () -> Items.CACTUS), LIFESTEAL(Rarity.RARE, () -> Items.GHAST_TEAR),
    CRITICAL(Rarity.EPIC, () -> Items.NETHERITE_AXE), REGENERATION(Rarity.EPIC, () -> Items.GLISTERING_MELON_SLICE), FROST(Rarity.EPIC, () -> Items.BLUE_ICE),
    EXECUTION(Rarity.LEGENDARY, () -> Items.WITHER_SKELETON_SKULL), SECOND_CHANCE(Rarity.LEGENDARY, () -> ModItems.ENDIUM_HEART.get());

    public final Rarity rarity;
    public final Supplier<Item> icon;

    Boost(Rarity rarity, Supplier<Item> icon) {
        this.rarity = rarity;
        this.icon = icon;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Three different ones. */
    static List<Boost> draw(RandomSource random, int count, int luck) {
        List<Boost> drawn = new ArrayList<>();
        while (drawn.size() < count) {
            Rarity rarity = Rarity.draw(random, luck);
            List<Boost> all = new ArrayList<>(List.of(values()));
            all.removeIf(boost -> boost.rarity != rarity || drawn.contains(boost));
            if (!all.isEmpty()) drawn.add(all.get(random.nextInt(all.size())));
        }
        return drawn;
    }
}
