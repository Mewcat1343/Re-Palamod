package net.mew.repalamod.content;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.alignment.AlignmentBookItem;
import net.mew.repalamod.content.alignment.CampPropBlock;
import net.mew.repalamod.content.block.SpikeBlock;
import net.mew.repalamod.content.block.TrapObsidianBlock;
import net.mew.repalamod.content.corruption.CorruptedContent;
import net.mew.repalamod.content.explosive.DynamiteItem;
import net.mew.repalamod.content.explosive.ModTntBlock;
import net.mew.repalamod.content.wither.WitherGemItem;
import net.mew.repalamod.content.wither.WitherReceptacleBlock;
import net.mew.repalamod.content.wither.WitherUpgradeItem;
import net.mew.repalamod.material.ModArmorMaterial;
import net.mew.repalamod.profile.Profile;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;

/** The items that leave with a setting of the world: then none of them is found, crafted, bought or shown. */
public final class OptionalContent {
    private static final Map<Item, Optional<Toggle>> OWNERS = new IdentityHashMap<>();

    private OptionalContent() {}

    @Nullable
    private static Toggle find(Item item) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        if (id == null || !id.getNamespace().equals(RepalamodMod.MODID)) return null;
        if (id.getPath().contains("mixed_endium")) return Toggle.MIXED_ENDIUM;
        Block block = Block.byItem(item);
        if (block instanceof CampPropBlock || item instanceof AlignmentBookItem || id.getPath().contains("nexus_shard") || item instanceof ArmorItem piece && (piece.getMaterial() == ModArmorMaterial.ORDER || piece.getMaterial() == ModArmorMaterial.CHAOS)) return Toggle.ALIGNMENT;
        boolean raid = item instanceof DynamiteItem || item instanceof WitherUpgradeItem || item instanceof WitherGemItem || block instanceof ModTntBlock || block instanceof TrapObsidianBlock
                || block instanceof SpikeBlock || block instanceof WitherReceptacleBlock || id.getPath().contains("obsidian");
        return raid ? Toggle.PILLAGE : null;
    }

    private static synchronized Optional<Toggle> owner(Item item) {
        return OWNERS.computeIfAbsent(item, each -> Optional.ofNullable(find(each)));
    }

    public static boolean allows(Profile profile, ItemLike item) {
        return CorruptedContent.allows(profile, item) && owner(item.asItem()).map(profile::is).orElse(true);
    }

    /** What gives one of these items, or cannot do without one, is gone with them. */
    public static Collection<Recipe<?>> recipes(Collection<Recipe<?>> all, Profile profile, RegistryAccess registries) {
        return CorruptedContent.recipes(all, profile, registries).stream().<Recipe<?>>filter(recipe -> !recipe.getId().getNamespace().equals(RepalamodMod.MODID) || allows(profile, recipe.getResultItem(registries).getItem())
                && recipe.getIngredients().stream().noneMatch(ingredient -> !ingredient.isEmpty() && Arrays.stream(ingredient.getItems()).noneMatch(stack -> allows(profile, stack.getItem())))).toList();
    }
}
