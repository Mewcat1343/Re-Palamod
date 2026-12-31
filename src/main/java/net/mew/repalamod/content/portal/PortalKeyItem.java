package net.mew.repalamod.content.portal;

import net.mew.repalamod.content.milestone.Milestones;
import net.mew.repalamod.content.faction.FactionEvents;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/** Lights a frame and remembers it; used on a second one of the same metal, joins both. */
public class PortalKeyItem extends Item {
    private static final String FIRST = "First", METAL = "Metal";

    public PortalKeyItem(Properties properties) {
        super(properties);
    }

    private static Optional<GlobalPos> first(ItemStack key) {
        CompoundTag tag = key.getTag();
        return tag == null || !tag.contains(FIRST) ? Optional.empty() : GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get(FIRST)).result();
    }

    /** The key takes the colour of the frame it remembers: 0 without one. */
    public static float metal(ItemStack key) {
        CompoundTag tag = key.getTag();
        if (tag == null) return 0.0F;
        for (PortalMetal metal : PortalMetal.values()) if (metal.getSerializedName().equals(tag.getString(METAL))) return (metal.ordinal() + 1) / 4.0F;
        return 0.0F;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        BlockPos pos = context.getClickedPos();
        PortalFrame frame = PortalFrame.around(level, pos);
        if (frame == null) return say(player, false, Component.translatable("message.repalamod.portal.frame"));
        if (!Profiles.of(level).is(Toggle.PORTALS)) return say(player, false, Component.translatable("message.repalamod.disabled"));
        if (!FactionEvents.mayBuild(player, level, frame.base())) return InteractionResult.FAIL;
        frame.light(level);
        level.playSound(null, pos, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 1.0F, 0.8F);

        ItemStack key = context.getItemInHand();
        GlobalPos here = GlobalPos.of(level.dimension(), frame.base());
        GlobalPos first = first(key).orElse(null);
        CompoundTag tag = key.getOrCreateTag();
        if (first == null || first.equals(here) || !frame.metal().getSerializedName().equals(tag.getString(METAL))) {
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, here).result().ifPresent(value -> tag.put(FIRST, value));
            tag.putString(METAL, frame.metal().getSerializedName());
            return say(player, true, Component.translatable("message.repalamod.portal.first"));
        }
        if (!frame.metal().crossesDimensions() && !first.dimension().equals(here.dimension())) return say(player, false, Component.translatable("message.repalamod.portal.dimension"));
        if (first.dimension().equals(here.dimension()) && Math.sqrt(first.pos().distSqr(here.pos())) > frame.metal().range) {
            return say(player, false, Component.translatable("message.repalamod.portal.far", frame.metal().range));
        }
        PortalLinks.of(server).link(first, here);
        if (player instanceof ServerPlayer traveller) Milestones.reach(traveller, "portal");
        tag.remove(FIRST);
        tag.remove(METAL);
        level.playSound(null, pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.4F, 1.6F);
        return say(player, true, Component.translatable("message.repalamod.portal.linked"));
    }

    private static InteractionResult say(Player player, boolean good, MutableComponent message) {
        player.displayClientMessage(message.withStyle(good ? ChatFormatting.GREEN : ChatFormatting.RED), true);
        return good ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return first(stack).isPresent();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".info").withStyle(ChatFormatting.GRAY));
        first(stack).ifPresent(first -> lines.add(Component.translatable("tooltip.repalamod.portal_key", first.pos().getX(), first.pos().getY(), first.pos().getZ()).withStyle(ChatFormatting.GOLD)));
    }
}
