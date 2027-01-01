package net.mew.repalamod.content.corruption;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.profile.Profile;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.RegistryAccess;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.RegistryObject;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/** What belongs to the corruption. Without the event none of it is found, crafted, bought or shown; only a lucky block of November may still bring one. */
public final class CorruptedContent {
    /** What that lucky block draws from. The block itself is among them, and it spreads. */
    private static final List<RegistryObject<? extends ItemLike>> PRIZES = List.of(ModBlocks.CORRUPTED_BLOCK, ModItems.CORRUPTED_POWDER, ModItems.CORRUPTED_STEEL_PLATE, ModItems.CORRUPTED_PARASITE, ModItems.CORRUPTED_SKULL,
            ModItems.CORRUPTED_TICKET, ModItems.CORRUPTED_POTION, ModItems.CORRUPTED_FREEZE_POTION, ModItems.CORRUPTION_IMMUNITY_POTION, ModItems.CORRUPTED_SWORD, ModItems.CORRUPTED_CHRONOMETER, ModItems.CORRUPTED_LEGENDARY_STONE,
            ModBlocks.CORRUPTED_LUCKY_DRAWER, ModItems.IMPERFECT_PURIFITE, ModItems.MEDIUM_PURIFITE, ModItems.AWESOME_PURIFITE, ModItems.PERFECT_PURIFITE, ModItems.DIVINE_PURIFITE);
    private static final List<RegistryObject<? extends ItemLike>> OTHERS = List.of(ModBlocks.CORRUPTED_ORE, ModBlocks.PURIFICATION_TABLE, ModItems.SYMBIOTIUM, ModItems.SYMBIOTIC_ARMOR_HELMET, ModItems.SYMBIOTIC_ARMOR_CHESTPLATE,
            ModItems.SYMBIOTIC_ARMOR_LEGGINGS, ModItems.SYMBIOTIC_ARMOR_BOOTS, ModItems.CORRUPTED_ZOMBIE_SPAWN_EGG, ModItems.CORRUPTED_SKELETON_SPAWN_EGG, ModItems.CORRUPTED_SLIME_SPAWN_EGG);
    private static final Set<Item> ITEMS = Collections.newSetFromMap(new IdentityHashMap<>());

    private CorruptedContent() {}

    public static synchronized boolean has(ItemLike item) {
        if (ITEMS.isEmpty()) for (var list : List.of(PRIZES, OTHERS)) list.forEach(each -> ITEMS.add(each.get().asItem()));
        return ITEMS.contains(item.asItem());
    }

    public static boolean allows(Profile profile, ItemLike item) {
        return profile.is(Toggle.CORRUPTION) || !has(item);
    }

    public static ItemStack prize(RandomSource random) {
        return new ItemStack(PRIZES.get(random.nextInt(PRIZES.size())).get());
    }

    /** Without the event, what gives one of these items or cannot do without one is gone. */
    public static Collection<Recipe<?>> recipes(Collection<Recipe<?>> all, Profile profile, RegistryAccess registries) {
        return profile.is(Toggle.CORRUPTION) ? all : all.stream().<Recipe<?>>filter(recipe -> !recipe.getId().getNamespace().equals(RepalamodMod.MODID) || !has(recipe.getResultItem(registries).getItem())
                && recipe.getIngredients().stream().noneMatch(ingredient -> !ingredient.isEmpty() && Arrays.stream(ingredient.getItems()).allMatch(stack -> has(stack.getItem())))).toList();
    }
}
