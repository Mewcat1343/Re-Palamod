package net.mew.repalamod.content.bedrock;

import net.mew.repalamod.client.bedrock.ShownItemRenderer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

/** The same model in the inventory, {@code scale} of its size, {@code lift} blocks higher. */
public class ShownItem extends BlockItem {
    public final String model, texture;
    public final float scale, lift;

    public ShownItem(Block block, Properties properties, String model, String texture, float scale) {
        this(block, properties, model, texture, scale, 0);
    }

    public ShownItem(Block block, Properties properties, String model, String texture, float scale, float lift) {
        super(block, properties);
        this.model = model;
        this.texture = texture;
        this.scale = scale;
        this.lift = lift;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(ShownItemRenderer.EXTENSIONS);
    }
}
