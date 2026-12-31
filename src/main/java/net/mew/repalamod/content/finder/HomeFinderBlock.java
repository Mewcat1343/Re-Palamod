package net.mew.repalamod.content.finder;

import net.mew.repalamod.content.block.FacingBlock;
import net.mew.repalamod.content.faction.Faction;
import net.mew.repalamod.content.faction.Factions;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** A click looks for the closest home of another faction. A click while sneaking turns it into a shield against the others. */
public class HomeFinderBlock extends FacingBlock {
    public static final int RANGE = 2_000, SHIELD = 64;
    /** Ticks it rests after a search. */
    private static final int REST = 6_000;
    /** The answer is that vague, in blocks. */
    private static final int STEP = 50;

    public enum Mode implements StringRepresentable {
        OFF, SEARCHING, PROTECTION;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Mode> MODE = EnumProperty.create("mode", Mode.class);

    public HomeFinderBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(MODE, Mode.OFF));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MODE);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer seeker)) return InteractionResult.sidedSuccess(level.isClientSide);
        Mode mode = state.getValue(MODE);
        if (!Profiles.server().is(Toggle.FACTIONS)) {
            say(seeker, "disabled");
        } else if (mode == Mode.SEARCHING || !player.isShiftKeyDown() && player.getCooldowns().isOnCooldown(asItem())) {
            say(seeker, "home_finder.rests");
        } else if (player.isShiftKeyDown()) {
            boolean on = mode != Mode.PROTECTION;
            level.setBlockAndUpdate(pos, state.setValue(MODE, on ? Mode.PROTECTION : Mode.OFF));
            level.playSound(null, pos, on ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.7F, 1.4F);
            say(seeker, on ? "home_finder.shield" : "home_finder.off", SHIELD);
        } else if (mode == Mode.PROTECTION) {
            say(seeker, "home_finder.shield", SHIELD);
        } else {
            level.setBlockAndUpdate(pos, state.setValue(MODE, Mode.SEARCHING));
            level.scheduleTick(pos, this, REST);
            player.getCooldowns().addCooldown(asItem(), REST);
            level.playSound(null, pos, SoundEvents.CONDUIT_ACTIVATE, SoundSource.BLOCKS, 0.8F, 1.6F);
            BlockPos home = search(server, pos, seeker);
            if (home == null) {
                say(seeker, "home_finder.nothing", RANGE);
            } else {
                int distance = Math.max(STEP, Mth.floor(Math.hypot(home.getX() - pos.getX(), home.getZ() - pos.getZ()) / STEP + 0.5) * STEP);
                say(seeker, "home_finder.found", distance, Component.translatable("message.repalamod.home_finder." + direction(pos, home)));
            }
        }
        return InteractionResult.CONSUME;
    }

    private static void say(ServerPlayer player, String key, Object... values) {
        player.displayClientMessage(Component.translatable("message.repalamod." + key, values), true);
    }

    /** The closest home of a faction that is neither the one of the seeker nor an ally, unless a shield hides it. */
    @Nullable
    static BlockPos search(ServerLevel level, BlockPos from, Player seeker) {
        Factions factions = Factions.of(level.getServer());
        Faction own = factions.of(seeker);
        HomeShields shields = HomeShields.of(level);
        return factions.all().stream().filter(faction -> own == null || !factions.allied(own, faction)).map(Faction::home).filter(Objects::nonNull)
                .filter(home -> home.dimension() == level.dimension()).map(GlobalPos::pos)
                .filter(home -> Math.hypot(home.getX() - from.getX(), home.getZ() - from.getZ()) <= RANGE && !shields.hides(home, SHIELD))
                .min(Comparator.comparingDouble(from::distSqr)).orElse(null);
    }

    /** One of the eight winds: "n", "ne", "e"... */
    static String direction(BlockPos from, BlockPos to) {
        double angle = Math.toDegrees(Math.atan2(to.getX() - from.getX(), from.getZ() - to.getZ()));
        return new String[] {"n", "ne", "e", "se", "s", "sw", "w", "nw"}[Math.floorMod((int) Math.round(angle / 45), 8)];
    }

    @Override
    @SuppressWarnings("deprecation")
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(MODE) == Mode.SEARCHING) level.setBlockAndUpdate(pos, state.setValue(MODE, Mode.OFF));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (level instanceof ServerLevel server) HomeShields.of(server).set(pos, state.getValue(MODE) == Mode.PROTECTION);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        super.onRemove(state, level, pos, next, moved);
        if (level instanceof ServerLevel server && !next.is(this)) HomeShields.of(server).set(pos, false);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(MODE) == Mode.PROTECTION && random.nextInt(3) == 0) level.addParticle(ParticleTypes.ENCHANT, pos.getX() + random.nextDouble(), pos.getY() + 1.3, pos.getZ() + random.nextDouble(), 0, 0.2, 0);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.repalamod.home_finder").withStyle(ChatFormatting.GRAY));
    }
}
