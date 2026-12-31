package net.mew.repalamod.gametest;

import net.mew.repalamod.content.block.ModdedWood;
import net.mew.repalamod.profile.Preset;
import net.mew.repalamod.profile.Profile;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.List;

@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class ProfileTests {
    @GameTest(template = "empty")
    public static void presetsSurviveSavingAndLoading(GameTestHelper helper) {
        for (Preset preset : Preset.values()) {
            Profile before = preset.draft().build();
            Profile after = Profile.fromJson(before.toJson());
            check(after.preset().equals(preset.id()) && after.toJson().equals(before.toJson()), preset + " changed when reloaded");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void editedProfilesAreCustomAndClamped(GameTestHelper helper) {
        Profile.Draft draft = Preset.V9.draft();
        draft.edit(Rate.PALADIUM_ORE, 999);
        draft.edit(Toggle.DYNAMITE, false);
        Profile profile = Profile.fromJson(draft.build().toJson());
        check(profile.preset().equals("custom"), "preset is " + profile.preset());
        check(profile.get(Rate.PALADIUM_ORE) == Rate.PALADIUM_ORE.max, "rate not clamped");
        check(!profile.is(Toggle.DYNAMITE) && profile.is(Toggle.HAMMER_AREA), "wrong toggles");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theWorldKeepsItsProfile(GameTestHelper helper) {
        check(Files.exists(helper.getLevel().getServer().getWorldPath(LevelResource.ROOT).resolve("repalamod-profile.json")), "profile not saved");
        check(Profiles.server().preset().equals("classic"), "profile is " + Profiles.server().preset());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyOreFollowsTheProfile(GameTestHelper helper) {
        helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE).entrySet().stream()
                // a cavern spans many chunks: it reads its rate itself
                .filter(entry -> entry.getKey().location().getNamespace().equals("repalamod") && !entry.getKey().location().getPath().equals("cavern"))
                .forEach(entry -> check(entry.getValue().placement().stream().anyMatch(net.mew.repalamod.worldgen.ProfileRatePlacement.class::isInstance),
                        entry.getKey().location() + " ignores the profile"));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void statsFollowTheProfile(GameTestHelper helper) {
        List<RegistryObject<Item>> paladium = List.of(ModItems.PALADIUM_HELMET, ModItems.PALADIUM_CHESTPLATE, ModItems.PALADIUM_LEGGINGS, ModItems.PALADIUM_BOOTS);
        List<RegistryObject<Item>> green = List.of(ModItems.GREEN_PALADIUM_HELMET, ModItems.GREEN_PALADIUM_CHESTPLATE, ModItems.GREEN_PALADIUM_LEGGINGS, ModItems.GREEN_PALADIUM_BOOTS);
        near(protection(paladium), 20, "classic paladium");
        near(protection(green), 21, "classic green paladium");
        near(damage(ModItems.AMETHYST_SWORD), 7.2, "classic amethyst sword");
        near(damage(ModItems.AMETHYST_FASTSWORD), 6, "classic amethyst fastsword");
        near(new ItemStack(ModItems.TITANE_HAMMER.get()).getMaxDamage(), 2999, "titane hammer");
        near(new ItemStack(ModItems.PALADIUM_BOW.get()).getMaxDamage(), 4999, "classic bow");
        with(Preset.CURRENT.draft().build(), () -> {
            near(protection(paladium), 21.5, "recent paladium");
            near(protection(green), 21.5, "recent green paladium");
            near(damage(ModItems.AMETHYST_SWORD), 7, "recent amethyst sword");
            near(damage(ModItems.ENDIUM_SWORD), 11.3, "recent endium sword");
            near(new ItemStack(ModItems.PALADIUM_CHESTPLATE.get()).getMaxDamage(), 16 * 260, "recent chestplate");
            near(new ItemStack(ModItems.PALADIUM_BOW.get()).getMaxDamage(), 900, "recent bow");
            near(new ItemStack(ModItems.ENDIUM_BIG_RING.get()).getMaxDamage(), 3200, "recent ring");
            near(new ItemStack(ModItems.ENDIUM_PICKAXE.get()).getDestroySpeed(Blocks.STONE.defaultBlockState()), 40, "recent endium pickaxe");
        });
        near(new ItemStack(ModItems.PALADIUM_BOW.get()).getMaxDamage(), 4999, "classic bow afterwards");
        helper.succeed();
    }

    /** On a recipe made for the test: those of the world must not change. */
    @GameTest(template = "empty")
    public static void moddedWoodCanLeaveVanillaRecipes(GameTestHelper helper) {
        ShapelessRecipe recipe = new ShapelessRecipe(new ResourceLocation("test"), "", CraftingBookCategory.MISC, new ItemStack(Items.STICK),
                NonNullList.of(Ingredient.EMPTY, Ingredient.of(ItemTags.PLANKS), Ingredient.of(Items.STRING)));
        ItemStack maple = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("repalamod", "maple_planks")));
        check(recipe.getIngredients().get(0).test(maple), "modded wood refused by default");
        ModdedWood.removeFrom(recipe);
        check(!recipe.getIngredients().get(0).test(maple) && recipe.getIngredients().get(0).test(new ItemStack(Items.OAK_PLANKS)), "wrong wood removed");
        check(recipe.getIngredients().get(1).test(new ItemStack(Items.STRING)), "other ingredient changed");
        helper.succeed();
    }

    private static double protection(List<RegistryObject<Item>> set) {
        return set.stream().mapToDouble(piece -> {
            ItemStack stack = new ItemStack(piece.get());
            return sum(stack, ((ArmorItem) stack.getItem()).getEquipmentSlot(), Attributes.ARMOR);
        }).sum();
    }

    private static double damage(RegistryObject<Item> weapon) {
        return 1 + sum(new ItemStack(weapon.get()), EquipmentSlot.MAINHAND, Attributes.ATTACK_DAMAGE);
    }

    private static double sum(ItemStack stack, EquipmentSlot slot, Attribute attribute) {
        return stack.getAttributeModifiers(slot).get(attribute).stream().mapToDouble(AttributeModifier::getAmount).sum();
    }

    /** The profile of a world cannot change: the test goes around it, and puts it back. */
    private static void with(Profile profile, Runnable checks) {
        try {
            Field field = Profiles.class.getDeclaredField("server");
            field.setAccessible(true);
            Object before = field.get(null);
            field.set(null, profile);
            try {
                checks.run();
            } finally {
                field.set(null, before);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void near(double value, double expected, String what) {
        check(Math.abs(value - expected) < 0.01, what + ": " + value + " instead of " + expected);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
