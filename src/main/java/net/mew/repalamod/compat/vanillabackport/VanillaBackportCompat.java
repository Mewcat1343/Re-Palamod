package net.mew.repalamod.compat.vanillabackport;

import com.blackgear.vanillabackport.common.level.items.spear.SpearItem;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.material.ToolMaterial;
import net.mew.repalamod.registry.ModTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The endium spear, one step above VanillaBackport's netherite one. Only loaded with that mod, which brings everything a spear does. */
public final class VanillaBackportCompat {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, RepalamodMod.MODID);

    // in seconds and blocks per second: swing, damage of a charge, delay, then how long and from what speed it dismounts, pushes and wounds
    public static final RegistryObject<Item> ENDIUM_SPEAR = ITEMS.register("endium_spear", () -> new SpearItem(ToolMaterial.ENDIUM.tier(5999, 17.5F, 6.1F, 11),
            1.2F, 1.35F, 0.35F, 2.25F, 6.5F, 5.0F, 5.1F, 8.0F, 4.6F, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    private VanillaBackportCompat() {}

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().equals(ModTabs.RE_PALAMOD.getKey())) event.accept(ENDIUM_SPEAR);
        });
    }
}
