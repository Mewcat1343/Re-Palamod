package net.mew.repalamod.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.mining.MiningWorld;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.stream.IntStream;
import java.util.stream.Stream;

/** Multiplies the number of attempts by a rate of the world's profile. 1.5 means one attempt, and a second one half of the time. */
public class ProfileRatePlacement extends PlacementModifier {
    public static final DeferredRegister<PlacementModifierType<?>> TYPES = DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, RepalamodMod.MODID);
    public static final Codec<ProfileRatePlacement> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.xmap(Rate::byId, Rate::id).fieldOf("rate").forGetter(placement -> placement.rate),
            Codec.BOOL.optionalFieldOf("bedrock", false).forGetter(placement -> placement.bedrock)).apply(instance, ProfileRatePlacement::new));
    public static final RegistryObject<PlacementModifierType<ProfileRatePlacement>> TYPE = TYPES.register("profile_rate", () -> () -> CODEC);

    private final Rate rate;
    /** Only in the worlds that take the content of Paladium Bedrock. */
    private final boolean bedrock;

    public ProfileRatePlacement(Rate rate, boolean bedrock) {
        this.rate = rate;
        this.bedrock = bedrock;
    }

    @Override
    public Stream<BlockPos> getPositions(PlacementContext context, RandomSource random, BlockPos pos) {
        if (bedrock && !Profiles.server().is(Toggle.BEDROCK_CONTENT)) return Stream.empty();
        if (rate == Rate.CORRUPTED_ORE && !Profiles.server().is(Toggle.CORRUPTION)) return Stream.empty();
        if ((rate == Rate.TREES || rate == Rate.SHINY_TREES) && !Profiles.server().is(Toggle.NATURAL_TREES)) return Stream.empty();
        double value = Profiles.server().get(rate) * MiningWorld.richness(context.getLevel().getLevel(), rate);
        int count = (int) value;
        if (value > count && random.nextDouble() < value - count) count++;
        return IntStream.range(0, count).mapToObj(i -> pos);
    }

    @Override
    public PlacementModifierType<?> type() {
        return TYPE.get();
    }
}
