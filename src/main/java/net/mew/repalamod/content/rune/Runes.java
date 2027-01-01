package net.mew.repalamod.content.rune;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.boss.GuardianBossEntity;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModTags;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/** What the runes of the dungeon equipment do for those who wear it. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Runes {
    static final ChatFormatting[] COLORS = {ChatFormatting.GREEN, ChatFormatting.BLUE, ChatFormatting.LIGHT_PURPLE, ChatFormatting.RED};
    /** Levels asked by the anvil for the second, third and fourth tier. */
    private static final int[] LEVELS = {10, 15, 20};
    private static final int BEAT = 200;
    private static final double MOST_AVOIDED = 0.6;

    private Runes() {}

    /** Points of all the armour worn and of the sword held. */
    static int total(LivingEntity entity, RuneStat stat) {
        if (!(entity instanceof Player) || !Profiles.of(entity.level()).is(Toggle.RUNES)) return 0;
        int points = 0;
        for (ItemStack stack : entity.getArmorSlots()) points += points(stack, stat);
        return entity.getMainHandItem().getItem() instanceof SwordItem ? points + points(entity.getMainHandItem(), stat) : points;
    }

    private static int points(ItemStack stack, RuneStat stat) {
        Rune rune = stack.is(ModTags.DUNGEON_GEAR) ? Rune.of(stack) : null;
        return rune == null ? 0 : rune.stats().getOrDefault(stat, 0);
    }

    static List<Component> lines(Rune rune) {
        return rune.stats().entrySet().stream().<Component>map(entry -> Component.literal("+" + entry.getValue() + " ").append(Component.translatable("rune.repalamod." + entry.getKey().id()))
                .withStyle(COLORS[rune.tier() - 1])).toList();
    }

    @SubscribeEvent
    public static void onAnvil(AnvilUpdateEvent event) {
        if (!(event.getLeft().getItem() instanceof RuneItem) || !(event.getRight().getItem() instanceof RuneItem)) return;
        Rune first = Rune.of(event.getLeft()), second = Rune.of(event.getRight()), better = first == null || second == null ? null : first.merge(second);
        if (better == null || !Profiles.of(event.getPlayer().level()).is(Toggle.RUNES)) return;
        event.setOutput(RuneItem.of(better));
        event.setCost(LEVELS[better.tier() - 2]);
        event.setMaterialCost(1);
    }

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        EquipmentSlot place = stack.getItem() instanceof ArmorItem armor ? armor.getEquipmentSlot() : stack.getItem() instanceof SwordItem ? EquipmentSlot.MAINHAND : null;
        if (place != event.getSlotType() || !stack.is(ModTags.DUNGEON_GEAR)) return;
        Rune rune = Rune.of(stack);
        if (rune == null || !Profiles.current().is(Toggle.RUNES)) return;
        rune.stats().forEach((stat, points) -> {
            if (stat.attribute == null) return;
            UUID id = UUID.nameUUIDFromBytes(("repalamod_rune" + event.getSlotType().getName() + stat.id()).getBytes(StandardCharsets.UTF_8));
            event.addModifier(stat.attribute.get(), new AttributeModifier(id, "Rune", points * stat.worth, AttributeModifier.Operation.ADDITION));
        });
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || event.getSource().getEntity() == null || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        int points = total(target, RuneStat.DODGE);
        if (points == 0 || target.getRandom().nextDouble() >= Math.min(MOST_AVOIDED, points * RuneStat.DODGE.worth)) return;
        event.setCanceled(true);
        target.level().playSound(null, target, SoundEvents.PLAYER_ATTACK_NODAMAGE, SoundSource.PLAYERS, 0.8F, 1.6F);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        float amount = event.getAmount();
        if (event.getSource().getEntity() instanceof Player attacker && attacker.getRandom().nextDouble() < total(attacker, RuneStat.CRITICAL) * RuneStat.CRITICAL.worth) {
            amount *= 1.5F;
            attacker.crit(event.getEntity());
        }
        if (!event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            double less = total(event.getEntity(), RuneStat.RESISTANCE) * RuneStat.RESISTANCE.worth;
            RuneStat own = event.getSource().getEntity() instanceof GuardianBossEntity boss ? RuneStat.against(boss.kind()) : null;
            if (own != null) less += total(event.getEntity(), own) * own.worth;
            amount *= (float) (1 - Math.min(MOST_AVOIDED, less));
        }
        event.setAmount(amount);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level().isClientSide || player.tickCount % 10 != 0 || !player.isAlive() || player.getHealth() >= player.getMaxHealth()) return;
        int heal = total(player, RuneStat.HEALTH_REGENERATION), speed = total(player, RuneStat.HEALTH_REGENERATION_SPEED);
        if (heal + speed == 0) return;
        int every = Math.max(1, (int) Math.round(BEAT / 10.0 / (1 + speed * RuneStat.HEALTH_REGENERATION_SPEED.worth)));
        if (player.tickCount / 10 % every == 0) player.heal((float) (Math.max(1, heal) * RuneStat.HEALTH_REGENERATION.worth));
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(ModTags.DUNGEON_GEAR)) return;
        Rune rune = Rune.of(stack);
        List<Component> lines = event.getToolTip();
        int at = Math.min(1, lines.size());
        if (rune == null) {
            lines.add(at, Component.translatable("rune.repalamod.empty").withStyle(ChatFormatting.YELLOW));
            return;
        }
        lines.addAll(at, lines(rune));
        lines.add(at, Component.translatable("rune.repalamod.merged", rune.tier()).withStyle(ChatFormatting.GRAY));
    }
}
