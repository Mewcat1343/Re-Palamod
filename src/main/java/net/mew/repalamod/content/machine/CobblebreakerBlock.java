package net.mew.repalamod.content.machine;

import net.mew.repalamod.registry.ModItems;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraftforge.registries.RegistryObject;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** Crushes cobblestone into particles, faster and in another colour with an upgrade. */
public class CobblebreakerBlock extends MachineBlock {
    public enum Upgrade implements StringRepresentable {
        NONE(null, 1.0F),
        AMETHYST(ModItems.AMETHYST_COBBLEBREAKER_UPGRADE, 1.5F),
        TITANE(ModItems.TITANE_COBBLEBREAKER_UPGRADE, 2.5F),
        PALADIUM(ModItems.PALADIUM_COBBLEBREAKER_UPGRADE, 4.0F);

        @Nullable
        private final RegistryObject<Item> item;
        public final float speed;

        Upgrade(@Nullable RegistryObject<Item> item, float speed) {
            this.item = item;
            this.speed = speed;
        }

        public static Upgrade of(ItemStack stack) {
            for (Upgrade upgrade : values()) {
                if (upgrade.item != null && stack.is(upgrade.item.get())) return upgrade;
            }
            return NONE;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Upgrade> UPGRADE = EnumProperty.create("upgrade", Upgrade.class);

    public CobblebreakerBlock(Properties properties) {
        super(properties, CobblebreakerBlockEntity::new);
        registerDefaultState(defaultBlockState().setValue(UPGRADE, Upgrade.NONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(UPGRADE));
    }
}
