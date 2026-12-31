package net.mew.repalamod.content.wither;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** What each {@link WitherKind} and upgrade changes in the fight. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class WitherEvents {
    private WitherEvents() {}

    /** A passive Wither leaves everybody alone until someone hurts it. */
    private static boolean calm(LivingEntity wither) {
        return WitherKind.of(wither) == WitherKind.PASSIVE && wither.getLastHurtByMob() == null;
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() != null && event.getEntity() instanceof WitherBoss wither && calm(wither)) event.setCanceled(true);
    }

    /** The two side heads choose their targets without asking the rest of the body. */
    @SubscribeEvent
    public static void onSkull(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide && event.getEntity() instanceof WitherSkull skull && skull.getOwner() instanceof WitherBoss wither && calm(wither)) event.setCanceled(true);
    }

    /** Passive and funny Withers do not break blocks. */
    @SubscribeEvent
    public static void onGriefing(EntityMobGriefingEvent event) {
        if (event.getEntity() == null) return;
        WitherKind kind = WitherKind.of(event.getEntity() instanceof WitherSkull skull ? skull.getOwner() : event.getEntity());
        if (kind == WitherKind.FUNNY || kind == WitherKind.PASSIVE) event.setResult(Event.Result.DENY);
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof WitherBoss wither) || event.getEntity() == wither) return;
        WitherKind kind = WitherKind.of(wither);
        if (kind != null) event.setAmount(event.getAmount() * kind.damage);
        if (kind == WitherKind.THIRSTY) wither.heal(event.getAmount());
        if (WitherUpgradeItem.Upgrade.SLIMY.on(wither)) event.getEntity().addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2), wither);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        WitherKind kind = WitherKind.of(event.getEntity());
        if (kind == null) return;
        switch (kind) {
            case FUNNY -> drop(event, ModItems.GIFT.get(), 2);
            case THIRSTY -> drop(event, ModItems.WITHER_DUST.get(), 1);
            case PREDATOR -> drop(event, ModItems.WITHER_DUST.get(), 2);
            case SUPREME -> {
                drop(event, ModItems.WITHER_DUST.get(), 4);
                drop(event, Items.NETHER_STAR, 1);
            }
            default -> {}
        }
    }

    private static void drop(LivingDropsEvent event, Item item, int count) {
        LivingEntity entity = event.getEntity();
        event.getDrops().add(new ItemEntity(entity.level(), entity.getX(), entity.getY(), entity.getZ(), new ItemStack(item, count)));
    }
}
