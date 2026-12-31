package net.mew.repalamod.content.tool;

import net.mew.repalamod.material.RecentStats;
import net.mew.repalamod.registry.ModItems;

import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class PaladiumBowItem extends BowItem {
	/** Damage bonus over the vanilla bow. */
	private static final double DAMAGE_MULTIPLIER = 1.05;

	public PaladiumBowItem() {
		super(new Item.Properties().durability(4999));
	}

	@Override
	public AbstractArrow customArrow(AbstractArrow arrow) {
		arrow.setBaseDamage(arrow.getBaseDamage() * DAMAGE_MULTIPLIER);
		return arrow;
	}

	@Override
	public int getMaxDamage(ItemStack stack) {
		return RecentStats.durability(this, super.getMaxDamage(stack));
	}

	@Override
	public int getEnchantmentValue() {
		return 7;
	}

	@Override
	public boolean isValidRepairItem(ItemStack stack, ItemStack repairStack) {
		return repairStack.is(ModItems.PALADIUM_INGOT.get());
	}
}
