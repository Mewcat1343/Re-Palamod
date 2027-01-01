package net.mew.repalamod.content.clicker;

import net.mew.repalamod.content.clicker.Clicker.Machine;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Bought once and kept. {@code target}: the building it is about, or the kind of buildings. {@code owned}: how many of
 * the target are asked for; {@code earned}: how many nuggets were to be made in all before it shows.
 */
public record Upgrade(Type type, int place, int target, double price, double modifier, Supplier<? extends ItemLike> icon, int owned, double earned) {
    public enum Type {
        /** Twice as much for each click. */
        CLICK,
        /** More from every building. */
        GLOBAL,
        /** Twice as much from one building. */
        BUILDING,
        /** A building is helped by each one of its own kind. */
        MANY,
        /** A building is helped by each one of the kind before it. */
        POSTERIOR,
        /** More from the tools, the machines or the wonders. */
        CATEGORY
    }

    public static final List<Upgrade> ALL = all();

    private static List<Upgrade> all() {
        List<Upgrade> all = new ArrayList<>();
        List<Supplier<? extends ItemLike>> gloves = List.of(ModItems.AMETHYST_SWORD, ModItems.TITANE_SWORD, ModItems.PALADIUM_SWORD, ModItems.AMETHYST_FASTSWORD, ModItems.TITANE_FASTSWORD, ModItems.PALADIUM_FASTSWORD,
                ModItems.AMETHYST_HAMMER, ModItems.TITANE_HAMMER, ModItems.PALADIUM_HAMMER, ModItems.GREEN_PALADIUM_SWORD, ModItems.ENDIUM_SWORD, ModItems.ENDIUM_GAUNTLET, ModItems.INFINITE_GAUNTLET);
        for (int i = 0; i < gloves.size(); i++) all.add(new Upgrade(Type.CLICK, i, 0, 100 * Math.pow(6, i), 2, gloves.get(i), 0, 50 * Math.pow(6, i)));
        List<Supplier<? extends ItemLike>> drops = List.of(ModItems.AMETHYST_NUGGET, ModItems.TITANE_NUGGET, ModItems.PALADIUM_NUGGET, ModItems.GREEN_PALADIUM_NUGGET, ModItems.ENDIUM_NUGGET, ModItems.COMPRESSED_PALADIUM, ModItems.COMPRESSED_ENDIUM);
        for (int i = 0; i < drops.size(); i++) all.add(new Upgrade(Type.GLOBAL, i, 0, 5e3 * Math.pow(80, i), 0.1, drops.get(i), 0, 2.5e3 * Math.pow(80, i)));
        Machine[] machines = Machine.values();
        int[] steps = {10, 25, 50, 100};
        double[] prices = {10, 150, 2e3, 3e5};
        for (Machine machine : machines) for (int i = 0; i < steps.length; i++) all.add(new Upgrade(Type.BUILDING, i, machine.ordinal(), machine.cost(0) * prices[i], 1, machine.icon, steps[i], 0));
        for (Machine machine : machines) if (machine.ordinal() % 2 == 0) all.add(new Upgrade(Type.MANY, machine.ordinal() / 2, machine.ordinal(), machine.cost(0) * 600, 0.01, machine.icon, 30, 0));
        for (Machine machine : machines) if (machine.ordinal() % 2 == 1) all.add(new Upgrade(Type.POSTERIOR, machine.ordinal() / 2, machine.ordinal(), machine.cost(0) * 800, 0.01, machine.icon, 15, 0));
        List<Supplier<? extends ItemLike>> kinds = List.of(ModItems.PALADIUM_PICKAXE, ModBlocks.CRUSHER, ModBlocks.ENDIUM_LUCKY_BLOCK);
        for (int i = 0; i < kinds.size(); i++) all.add(new Upgrade(Type.CATEGORY, i, i, 1e5 * Math.pow(3e3, i), 0.5, kinds.get(i), 0, 5e4 * Math.pow(3e3, i)));
        return List.copyOf(all);
    }

    /** Saved by this name: the list may grow. */
    public String id() {
        return type.name().toLowerCase(java.util.Locale.ROOT) + "_" + (type == Type.BUILDING ? target + "_" : "") + place;
    }

    public boolean open(int[] machines, double all) {
        return all >= earned && (owned == 0 || machines[target] >= owned);
    }

    /** What it adds to the production of a building, 1 being as much as the building itself. */
    double helps(Machine machine, int[] machines) {
        return switch (type) {
            case CLICK -> 0;
            case GLOBAL -> modifier;
            case BUILDING -> target == machine.ordinal() ? modifier : 0;
            case MANY -> target == machine.ordinal() ? modifier * machines[target] : 0;
            case POSTERIOR -> target == machine.ordinal() ? modifier * machines[target - 1] : 0;
            case CATEGORY -> target == machine.category() ? modifier : 0;
        };
    }
}
