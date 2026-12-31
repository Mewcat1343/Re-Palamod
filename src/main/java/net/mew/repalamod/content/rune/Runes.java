package net.mew.repalamod.content.rune;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.rune.RuneStat.Gear;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Up to three runes on a weapon, an armour or a tool. What each brings is drawn when it is set. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Runes {
    public static final int MAX = 3;
    static final ChatFormatting[] COLORS = {ChatFormatting.GREEN, ChatFormatting.BLUE, ChatFormatting.LIGHT_PURPLE, ChatFormatting.RED};
    private static final String ROOT = "repalamod_runes";
    private static final float COMMON_FRAGMENT_CHANCE = 0.02F, RARE_FRAGMENT_CHANCE = 0.005F;

    public record Rune(RuneStat stat, int quality) {}

    private Runes() {}

    public static List<Rune> of(ItemStack stack) {
        if (!stack.hasTag() || !stack.getTag().contains(ROOT)) return List.of();
        List<Rune> runes = new ArrayList<>();
        for (Tag entry : stack.getTag().getList(ROOT, Tag.TAG_COMPOUND)) {
            CompoundTag tag = (CompoundTag) entry;
            for (RuneStat stat : RuneStat.values()) {
                if (stat.id().equals(tag.getString("Stat"))) runes.add(new Rune(stat, tag.getInt("Quality")));
            }
        }
        return runes;
    }

    public static boolean canAdd(ItemStack stack) {
        return Gear.of(stack) != null && of(stack).size() < MAX;
    }

    public static RuneStat add(ItemStack stack, int quality, RandomSource random) {
        List<RuneStat> choice = List.of(RuneStat.values()).stream().filter(stat -> stat.gear == Gear.of(stack)).toList();
        RuneStat stat = choice.get(random.nextInt(choice.size()));
        CompoundTag tag = new CompoundTag();
        tag.putString("Stat", stat.id());
        tag.putInt("Quality", quality);
        ListTag list = stack.getOrCreateTag().getList(ROOT, Tag.TAG_COMPOUND);
        list.add(tag);
        stack.getOrCreateTag().put(ROOT, list);
        return stat;
    }

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        List<Rune> runes = of(event.getItemStack());
        if (runes.isEmpty() || Gear.of(event.getItemStack()) == null || Gear.of(event.getItemStack()).slot(event.getItemStack()) != event.getSlotType() || !Profiles.current().is(Toggle.RUNES)) return;
        for (int i = 0; i < runes.size(); i++) {
            Rune rune = runes.get(i);
            if (rune.stat.attribute == null) continue;
            UUID id = UUID.nameUUIDFromBytes((ROOT + event.getSlotType().getName() + i + rune.stat.id()).getBytes(StandardCharsets.UTF_8));
            event.addModifier(rune.stat.attribute.get(), new AttributeModifier(id, "Rune", rune.stat.value(rune.quality), rune.stat.operation));
        }
    }

    @SubscribeEvent
    public static void onMining(PlayerEvent.BreakSpeed event) {
        ItemStack tool = event.getEntity().getMainHandItem();
        List<Rune> runes = of(tool);
        if (runes.isEmpty() || !Profiles.of(event.getEntity().level()).is(Toggle.RUNES)) return;
        double bonus = runes.stream().filter(rune -> rune.stat == RuneStat.HASTE).mapToDouble(rune -> rune.stat.value(rune.quality)).sum();
        event.setNewSpeed(event.getNewSpeed() * (float) (1.0D + bonus));
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        List<Rune> runes = of(event.getItemStack());
        if (runes.isEmpty()) return;
        int line = 1;
        for (Rune rune : runes) {
            Component name = Component.translatable("rune.repalamod." + rune.stat.id());
            Component text = rune.stat != RuneStat.HASTE ? name : Component.translatable("rune.repalamod.haste.value", Math.round(rune.stat.value(rune.quality) * 100));
            event.getToolTip().add(Math.min(line++, event.getToolTip().size()), Component.literal("\u25c6 ").append(text).withStyle(COLORS[Math.max(0, Math.min(COLORS.length - 1, rune.quality))]));
        }
        for (int i = runes.size(); i < MAX; i++) {
            event.getToolTip().add(Math.min(line++, event.getToolTip().size()), Component.literal("\u25c7 ").append(Component.translatable("rune.repalamod.empty")).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead instanceof Enemy) || !(event.getSource().getEntity() instanceof Player) || !Profiles.server().is(Toggle.RUNES)) return;
        float drawn = dead.getRandom().nextFloat();
        Item found = drawn < RARE_FRAGMENT_CHANCE ? ModItems.RARE_RUNE_FRAGMENT.get() : drawn < RARE_FRAGMENT_CHANCE + COMMON_FRAGMENT_CHANCE ? ModItems.COMMON_RUNE_FRAGMENT.get() : null;
        if (found != null) event.getDrops().add(new ItemEntity(dead.level(), dead.getX(), dead.getY(), dead.getZ(), new ItemStack(found)));
    }
}
