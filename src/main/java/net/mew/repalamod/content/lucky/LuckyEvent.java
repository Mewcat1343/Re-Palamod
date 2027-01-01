package net.mew.repalamod.content.lucky;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.corruption.CorruptedContent;
import net.mew.repalamod.profile.Profile;
import net.mew.repalamod.profile.Profiles;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** What a lucky block may bring. {@code icon} is the item that stands for it, or null when it has a picture of its own. */
public record LuckyEvent(LuckyPool pool, String id, @Nullable String icon, int rarity, Tone tone, List<String> items, LuckyEffects effect) {
    public enum Tone { GOOD, NEUTRAL, BAD }

    static final String CORRUPTION = "corruption";

    /** Without the corruption, its items only come from the event of that name. */
    public boolean happens(Profile profile) {
        return id.equals(CORRUPTION) || icon == null || CorruptedContent.allows(profile, iconStack().getItem());
    }

    public Component name() {
        return Component.translatable("lucky.repalamod." + pool.id() + "." + id);
    }

    public ResourceLocation picture() {
        return RepalamodMod.id("textures/gui/lucky/" + pool.id() + "/" + id + ".png");
    }

    public ItemStack iconStack() {
        return icon == null ? ItemStack.EMPTY : new ItemStack(ForgeRegistries.ITEMS.getValue(LuckyEffects.name(icon)));
    }

    /** What it gives, without the rewards of the table of the block. */
    public List<ItemStack> gifts() {
        return items.stream().map(LuckyEffects::stack).toList();
    }

    /** Between 0 and 1, among all the events of its pool. */
    public double chance() {
        return happens(Profiles.current()) ? weight() / pool.happening(Profiles.current()).stream().mapToDouble(LuckyEvent::weight).sum() : 0;
    }

    /** An event of rarity 20 comes ten times as often as one of rarity 200. */
    double weight() {
        return 1.0D / rarity;
    }
}
