package net.mew.repalamod.content.wither;

import net.mew.repalamod.content.Details;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Calls a Wither on the block it is used on. */
public class WitherGemItem extends Item {
    private final WitherKind kind;

    public WitherGemItem(Properties properties, WitherKind kind) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        if (!Profiles.of(level).is(Toggle.WITHER_GEMS) || level.getDifficulty() == Difficulty.PEACEFUL) {
            player.displayClientMessage(Component.translatable("message.repalamod.disabled").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        if (!level.mayInteract(player, pos) || !level.noCollision(EntityType.WITHER.getAABB(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D))) return InteractionResult.FAIL;
        if (summon(server, pos, kind) == null) return InteractionResult.FAIL;
        if (!player.getAbilities().instabuild) context.getItemInHand().shrink(1);
        return InteractionResult.CONSUME;
    }

    @Nullable
    public static WitherBoss summon(ServerLevel level, BlockPos pos, WitherKind kind) {
        return EntityType.WITHER.spawn(level, null, wither -> {
            kind.mark(wither);
            wither.getAttribute(Attributes.MAX_HEALTH).setBaseValue(kind.health);
            if (kind != WitherKind.NORMAL) wither.setCustomName(Component.translatable(kind.translationKey()));
            wither.makeInvulnerable();
        }, pos, MobSpawnType.MOB_SUMMONED, false, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Details.line(kind.translationKey() + ".help"));
    }
}
