package net.mew.repalamod.content.cave;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.registry.ModItems;
import net.mew.repalamod.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.Locale;

/** A geode of the caves. The crusher opens its shell, then a right click takes what is inside. */
public class GeodeItem extends Item {
    public enum Rarity {
        COMMON(ChatFormatting.GREEN), RARE(ChatFormatting.AQUA), EPIC(ChatFormatting.LIGHT_PURPLE), LEGENDARY(ChatFormatting.RED);

        private final ChatFormatting color;

        Rarity(ChatFormatting color) {
            this.color = color;
        }

        Item opened() {
            return (switch (this) {
                case COMMON -> ModItems.OPENED_COMMON_GEODE;
                case RARE -> ModItems.OPENED_RARE_GEODE;
                case EPIC -> ModItems.OPENED_EPIC_GEODE;
                case LEGENDARY -> ModItems.OPENED_LEGENDARY_GEODE;
            }).get();
        }

        private SoundEvent sound() {
            return (switch (this) {
                case COMMON -> ModSounds.GEODE_COMMON;
                case RARE -> ModSounds.GEODE_RARE;
                case EPIC -> ModSounds.GEODE_EPIC;
                case LEGENDARY -> ModSounds.GEODE_LEGENDARY;
            }).get();
        }
    }

    final Rarity rarity;
    final boolean opened;

    public GeodeItem(Rarity rarity, boolean opened) {
        super(new Properties().stacksTo(opened ? 16 : 64));
        this.rarity = rarity;
        this.opened = opened;
    }

    @Override
    public Component getName(ItemStack stack) {
        return super.getName(stack).copy().withStyle(rarity.color);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!opened) return InteractionResultHolder.pass(stack);
        if (level instanceof ServerLevel server) {
            LootParams loot = new LootParams.Builder(server).withParameter(LootContextParams.ORIGIN, player.position()).withParameter(LootContextParams.THIS_ENTITY, player).withLuck(player.getLuck()).create(LootContextParamSets.CHEST);
            server.getServer().getLootData().getLootTable(RepalamodMod.id("gameplay/geode_" + rarity.name().toLowerCase(Locale.ROOT))).getRandomItems(loot).forEach(item -> player.getInventory().placeItemBackInInventory(item));
            level.playSound(null, player.blockPosition(), rarity.sound(), SoundSource.PLAYERS, 0.8F, 1);
        }
        if (!player.getAbilities().instabuild) stack.shrink(1);
        player.getCooldowns().addCooldown(this, 10);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
