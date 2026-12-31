package net.mew.repalamod.content.modifier;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = "repalamod")
public final class ModifierEvents {
    private static final UUID DAMAGE_ID = UUID.fromString("5a4d2f0e-6f0b-4b8e-9d3c-0c8d1f6a7b21");
    /** The wiki only gives the three levels: one point each is a choice of this mod. */
    private static final double DAMAGE_PER_MODIFIER = 1.0D;
    private static final int FLAME_SECONDS_PER_MODIFIER = 3;
    private static final float KNOCKBACK_PER_MODIFIER = 0.75F;

    private ModifierEvents() {}

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        int damage = event.getSlotType() == EquipmentSlot.MAINHAND ? Modifiers.count(event.getItemStack(), Modifier.DAMAGE) : 0;
        if (damage > 0) event.addModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(DAMAGE_ID, "Damage modifier", DAMAGE_PER_MODIFIER * damage, AttributeModifier.Operation.ADDITION));
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        if (!(event.getSource().getEntity() instanceof Player attacker) || attacker == target) return;
        if (event.getSource().getDirectEntity() != attacker) return;

        ItemStack tool = attacker.getMainHandItem();
        if (!Modifiers.isTool(tool)) return;

        int flame = Modifiers.count(tool, Modifier.FLAME);
        if (flame > 0) target.setSecondsOnFire(FLAME_SECONDS_PER_MODIFIER * flame);

        int knockback = Modifiers.count(tool, Modifier.KNOCKBACK);
        if (knockback > 0) {
            float yaw = attacker.getYRot() * ((float) Math.PI / 180F);
            target.knockback(KNOCKBACK_PER_MODIFIER * knockback, Mth.sin(yaw), -Mth.cos(yaw));
        }
    }
}
