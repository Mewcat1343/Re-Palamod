package net.mew.repalamod.content.modifier;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.mew.repalamod.content.bedrock.BedrockContent;
import net.mew.repalamod.content.corruption.CorruptedContent;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

import java.util.function.Supplier;

/** Takes what comes from Paladium Bedrock, or from the corruption, out of every chest, monster and ore, when the world does not want it. */
public class BedrockLootModifier extends LootModifier {
    public static final Supplier<Codec<BedrockLootModifier>> CODEC =
            Suppliers.memoize(() -> RecordCodecBuilder.create(instance -> codecStart(instance).apply(instance, BedrockLootModifier::new)));

    public BedrockLootModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        BlockState broken = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        // what a player had laid is given back, whatever the world has become since
        Item own = broken == null || broken.is(ModBlocks.CORRUPTED_ORE.get()) ? null : broken.getBlock().asItem();
        loot.replaceAll(stack -> own != null && stack.is(own) && CorruptedContent.has(own) ? stack : BedrockContent.of(stack));
        loot.removeIf(ItemStack::isEmpty);
        return loot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
