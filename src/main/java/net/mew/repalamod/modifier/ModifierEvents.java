package net.mew.repalamod.modifier;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "repalamod")
public final class ModifierEvents {
    private static final int FLAME_SECONDS_PER_MODIFIER = 3;
    private static final float KNOCKBACK_PER_MODIFIER = 0.75F;

    private ModifierEvents() {}

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player target)) return;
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