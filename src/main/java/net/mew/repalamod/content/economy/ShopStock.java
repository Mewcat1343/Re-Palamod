package net.mew.repalamod.content.economy;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.bedrock.BedrockContent;
import net.mew.repalamod.content.corruption.CorruptedContent;
import net.mew.repalamod.content.treasure.Seasons;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * What the shop buys and sells: one file per category in {@code data/<name>/repalamod_shop/}, so that a data pack can
 * change the prices.
 */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class ShopStock extends SimpleJsonResourceReloadListener {
    /** A price of zero: not sold to the players, or not bought from them. */
    public record Entry(Item item, long buy, long sell) {
        /** With the rate of the world, but never more than the price of the shop: that would be endless money. */
        public long sellNow() {
            long price = sell == 0 ? 0 : Math.max(1, Math.round(sell * Profiles.server().get(Rate.SHOP_SALES)));
            if (Profiles.server().get(Rate.SHOP_SALES) == 0) return 0;
            return buy > 0 ? Math.min(price, buy) : price;
        }
    }

    public record Category(String name, Item icon, int order, List<Entry> entries) {}

    private static volatile List<Category> categories = List.of(), javaCategories = List.of();

    private ShopStock() {
        super(new Gson(), "repalamod_shop");
    }

    /** Without what the world does not have, and without the lucky blocks of the other seasons. */
    public static List<Category> categories() {
        LocalDate today = LocalDate.now();
        return (Profiles.server().is(Toggle.BEDROCK_CONTENT) ? categories : javaCategories).stream()
                .map(category -> new Category(category.name, category.icon, category.order, category.entries.stream().filter(entry -> Seasons.sold(entry.item, today) && CorruptedContent.allows(Profiles.server(), entry.item)).toList()))
                .filter(category -> !category.entries.isEmpty()).toList();
    }

    @SubscribeEvent
    public static void onReload(AddReloadListenerEvent event) {
        event.addListener(new ShopStock());
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<Category> read = new ArrayList<>();
        files.forEach((id, json) -> {
            try {
                JsonObject file = GsonHelper.convertToJsonObject(json, "category");
                List<Entry> entries = new ArrayList<>();
                for (JsonElement each : GsonHelper.getAsJsonArray(file, "entries")) {
                    JsonObject entry = GsonHelper.convertToJsonObject(each, "entry");
                    Item item = item(GsonHelper.getAsString(entry, "item"));
                    // the item of a mod that is not installed
                    if (item == Items.AIR) continue;
                    entries.add(new Entry(item, Math.max(0, GsonHelper.getAsLong(entry, "buy", 0)), Math.max(0, GsonHelper.getAsLong(entry, "sell", 0))));
                }
                read.add(new Category(id.getPath(), item(GsonHelper.getAsString(file, "icon")), GsonHelper.getAsInt(file, "order", 100), List.copyOf(entries)));
            } catch (RuntimeException error) {
                RepalamodMod.LOGGER.error("Shop category {} is not readable: {}", id, error.getMessage());
            }
        });
        read.sort(Comparator.comparingInt(Category::order).thenComparing(Category::name));
        categories = List.copyOf(read);
        javaCategories = categories.stream().map(category -> new Category(category.name, category.icon, category.order, category.entries.stream().filter(entry -> !BedrockContent.has(entry.item)).toList())).toList();
    }

    private static Item item(String id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        return item == null ? Items.AIR : item;
    }
}
