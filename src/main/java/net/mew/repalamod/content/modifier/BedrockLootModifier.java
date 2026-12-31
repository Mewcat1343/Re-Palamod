package net.mew.repalamod.content.modifier;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.mew.repalamod.content.bedrock.BedrockContent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

import java.util.function.Supplier;

/** Takes what comes from Paladium Bedrock out of every chest, monster and ore, when the world does not want it. */
public class BedrockLootModifier extends LootModifier {
    public static final Supplier<Codec<BedrockLootModifier>> CODEC =
            Suppliers.memoize(() -> RecordCodecBuilder.create(instance -> codecStart(instance).apply(instance, BedrockLootModifier::new)));

    public BedrockLootModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        loot.replaceAll(BedrockContent::of);
        loot.removeIf(ItemStack::isEmpty);
        return loot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
