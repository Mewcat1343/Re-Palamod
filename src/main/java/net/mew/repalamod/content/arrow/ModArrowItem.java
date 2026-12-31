package net.mew.repalamod.content.arrow;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** An arrow that does something more to the creature it hits. */
public class ModArrowItem extends ArrowItem {
    @FunctionalInterface
    public interface Hit {
        void apply(ModArrowEntity arrow, LivingEntity target);
    }

    private final Hit hit;

    public ModArrowItem(Properties properties, Hit hit) {
        super(properties);
        this.hit = hit;
    }

    void hit(ModArrowEntity arrow, LivingEntity target) {
        hit.apply(arrow, target);
    }

    @Override
    public AbstractArrow createArrow(Level level, ItemStack stack, LivingEntity shooter) {
        return new ModArrowEntity(level, shooter, stack);
    }
}
