package net.mew.repalamod.content.amulet;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.material.ModArmorMaterial;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import org.jetbrains.annotations.Nullable;

/** An amulet set in a piece of the best armours, by the anvil of paladium: its effect then lasts as long as the piece is worn. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class AmuletFusion {
    /** Levels asked by the anvil. */
    public static final int COST = 15;
    private static final String TAG = "Amulet";

    private AmuletFusion() {}

    private static boolean takes(ItemStack armor) {
        if (!(armor.getItem() instanceof ArmorItem piece)) return false;
        ArmorMaterial material = piece.getMaterial();
        return material == ModArmorMaterial.PALADIUM || material == ModArmorMaterial.ORDER || material == ModArmorMaterial.CHAOS || material == ModArmorMaterial.GREEN_PALADIUM || material == ModArmorMaterial.MIXED_ENDIUM || material == ModArmorMaterial.ENDIUM;
    }

    /** The piece with the amulet in it, or nothing when they do not go together. A piece holds one amulet. */
    public static ItemStack merge(ItemStack armor, ItemStack amulet) {
        if (!(amulet.getItem() instanceof AmuletItem) || !takes(armor) || of(armor) != null) return ItemStack.EMPTY;
        ItemStack merged = armor.copy();
        merged.getOrCreateTag().putString(TAG, String.valueOf(ForgeRegistries.ITEMS.getKey(amulet.getItem())));
        return merged;
    }

    @Nullable
    public static AmuletItem of(ItemStack armor) {
        ResourceLocation id = armor.hasTag() ? ResourceLocation.tryParse(armor.getTag().getString(TAG)) : null;
        return id != null && ForgeRegistries.ITEMS.getValue(id) instanceof AmuletItem amulet ? amulet : null;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level().isClientSide || player.tickCount % 20 != 0 || !Profiles.server().is(Toggle.AMULETS)) return;
        for (ItemStack piece : player.getArmorSlots()) {
            AmuletItem amulet = of(piece);
            if (amulet != null) amulet.give(player);
        }
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        AmuletItem amulet = of(event.getItemStack());
        if (amulet != null) event.getToolTip().add(Math.min(1, event.getToolTip().size()), amulet.describe().copy().withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
