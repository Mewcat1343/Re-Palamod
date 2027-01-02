package net.mew.repalamod.content.amulet;

import net.mew.repalamod.content.Details;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/** Gives its effect while it is held in the off hand, or from the armour it was {@link AmuletFusion merged} with. */
public class AmuletItem extends Item {
    /** Above 10 seconds, or night vision would flicker. */
    private static final int DURATION = 240;

    private final Supplier<MobEffect> effect;
    private final boolean onlySneaking;

    public AmuletItem(Properties properties, Supplier<MobEffect> effect, boolean onlySneaking) {
        super(properties);
        this.effect = effect;
        this.onlySneaking = onlySneaking;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || entity.tickCount % 20 != 0 || !(entity instanceof LivingEntity living)) return;
        if (living.getOffhandItem() != stack || !Profiles.server().is(Toggle.AMULETS)) return;
        give(living);
    }

    void give(LivingEntity living) {
        if (onlySneaking && !living.isShiftKeyDown()) return;
        living.addEffect(new MobEffectInstance(effect.get(), onlySneaking ? 30 : DURATION, 0, true, false, true));
    }

    Component describe() {
        return Component.translatable(onlySneaking ? "tooltip.repalamod.amulet.worn.sneaking" : "tooltip.repalamod.amulet.worn", effect.get().getDisplayName());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Details.line(onlySneaking ? "tooltip.repalamod.amulet.sneaking" : "tooltip.repalamod.amulet", effect.get().getDisplayName()));
        lines.add(Details.line("tooltip.repalamod.amulet.fusion"));
    }
}
