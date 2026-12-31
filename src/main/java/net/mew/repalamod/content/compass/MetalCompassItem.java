package net.mew.repalamod.content.compass;

import net.mew.repalamod.content.faction.Factions;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** The needle does not look for the north: each metal seeks something else. */
public class MetalCompassItem extends Item {
    private static final String TARGET = "Target", CHOICE = "Choice";
    private static final int CHOICES = 5, PERIOD = 20;
    private static final double SIGHT = 1_000;

    public enum Quest {
        /** The bed of the holder, or the place where the world begins. */
        HOME,
        /** Where the holder died last. */
        DEATH,
        /** The closest dungeons of the explored land; a click goes to the next one. */
        DUNGEON,
        /** The closest player who is neither a friend, nor hidden, nor invisible. */
        PREY
    }

    public final Quest quest;

    public MetalCompassItem(Quest quest, Properties properties) {
        super(properties);
        this.quest = quest;
    }

    @Nullable
    public static GlobalPos target(ItemStack compass) {
        CompoundTag tag = compass.getTag();
        return tag == null || !tag.contains(TARGET) ? null : GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get(TARGET)).result().orElse(null);
    }

    @Override
    public void inventoryTick(ItemStack compass, Level level, Entity holder, int slot, boolean selected) {
        if (holder instanceof ServerPlayer player && holder.tickCount % PERIOD == 0) seek(compass, player);
    }

    /** Writes only what changed: every write is sent to the client. */
    public void seek(ItemStack compass, ServerPlayer player) {
        GlobalPos found = find(compass, player);
        if (Objects.equals(found, target(compass))) return;
        if (found == null) compass.removeTagKey(TARGET);
        else GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, found).result().ifPresent(value -> compass.getOrCreateTag().put(TARGET, value));
    }

    @Nullable
    private GlobalPos find(ItemStack compass, ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (!Profiles.of(level).is(Toggle.GADGETS)) return null;
        return switch (quest) {
            case HOME -> player.getRespawnPosition() != null ? GlobalPos.of(player.getRespawnDimension(), player.getRespawnPosition())
                    : GlobalPos.of(Level.OVERWORLD, player.server.overworld().getSharedSpawnPos());
            case DEATH -> player.getLastDeathLocation().orElse(null);
            case DUNGEON -> {
                List<BlockPos> places = DungeonLog.of(level).closest(player.blockPosition(), CHOICES);
                yield places.isEmpty() ? null : GlobalPos.of(level.dimension(), places.get(choice(compass) % places.size()));
            }
            case PREY -> level.players().stream().filter(other -> other != player && other.isAlive() && !other.isSpectator() && !other.isCreative() && !other.isInvisible()
                            && other.distanceToSqr(player) < SIGHT * SIGHT && !Factions.of(player.server).friendly(player, other))
                    .min(Comparator.comparingDouble(player::distanceToSqr)).map(prey -> GlobalPos.of(level.dimension(), prey.blockPosition())).orElse(null);
        };
    }

    private static int choice(ItemStack compass) {
        return compass.hasTag() ? compass.getTag().getInt(CHOICE) : 0;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack compass = player.getItemInHand(hand);
        if (player instanceof ServerPlayer holder) {
            if (quest == Quest.DUNGEON) compass.getOrCreateTag().putInt(CHOICE, (choice(compass) + 1) % CHOICES);
            seek(compass, holder);
            GlobalPos target = target(compass);
            boolean here = target != null && target.dimension().equals(level.dimension());
            Component answer = target == null ? Component.translatable(getDescriptionId() + ".none").withStyle(ChatFormatting.RED)
                    : here ? Component.translatable("message.repalamod.compass", (int) Math.sqrt(flat(player.blockPosition(), target.pos()))).withStyle(ChatFormatting.GOLD)
                    : Component.translatable("message.repalamod.compass.elsewhere").withStyle(ChatFormatting.RED);
            player.displayClientMessage(answer, true);
            level.playSound(null, player.blockPosition(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 0.6F, 1.2F);
        }
        return InteractionResultHolder.sidedSuccess(compass, level.isClientSide);
    }

    private static double flat(BlockPos a, BlockPos b) {
        double x = a.getX() - b.getX(), z = a.getZ() - b.getZ();
        return x * x + z * z;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean slotChanged) {
        return slotChanged || !before.is(after.getItem());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".info").withStyle(ChatFormatting.GRAY));
    }
}
