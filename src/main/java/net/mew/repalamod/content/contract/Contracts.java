package net.mew.repalamod.content.contract;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.consumable.QuestBoost;
import net.mew.repalamod.content.quest.Quests;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.ItemFishedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Moves the contracts forward. One action counts for one contract: the first of the inventory that wants it. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Contracts {
    private static final float PARCHMENT_CHANCE = 0.01F;

    private Contracts() {}

    /** {@code what}: the block broken, the type of the creature killed, or the contract itself for the other actions. */
    public static void count(ServerPlayer player, Object what) {
        if (player.isCreative()) return;
        once(player, what);
        if (QuestBoost.on(player)) once(player, what);
    }

    private static void once(ServerPlayer player, Object what) {
        Quests.count(player, what);
        net.mew.repalamod.content.faction.FactionQuests.count(player, what);
        if (!Profiles.server().is(Toggle.CONTRACTS)) return;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.is(ModItems.SCROLL.get()) || ContractItem.done(stack) >= ContractItem.contract(stack).goal || !ContractItem.contract(stack).counts(what)) continue;
            int done = ContractItem.done(stack) + 1;
            ContractItem.setDone(stack, done);
            if (done < ContractItem.contract(stack).goal) return;
            player.displayClientMessage(Component.translatable("message.repalamod.contract.done"), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.4F);
            return;
        }
    }

    @SubscribeEvent
    public static void onFished(ItemFishedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) count(player, Contract.FISHING);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead instanceof Enemy) || !(event.getSource().getEntity() instanceof Player) || !Profiles.server().is(Toggle.CONTRACTS)) return;
        if (dead.getRandom().nextFloat() < PARCHMENT_CHANCE) event.getDrops().add(new ItemEntity(dead.level(), dead.getX(), dead.getY(), dead.getZ(), new ItemStack(ModItems.PARCHMENT.get())));
    }
}
